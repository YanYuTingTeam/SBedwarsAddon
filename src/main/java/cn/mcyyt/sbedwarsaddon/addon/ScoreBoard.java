package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.Team;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.manager.PlaceholderManager;
import cn.mcyyt.sbedwarsaddon.placeholder.Placeholder;
import cn.mcyyt.sbedwarsaddon.storage.PlayerGameStorage;
import cn.mcyyt.sbedwarsaddon.utils.PlaceholderAPIUtil;
import cn.mcyyt.sbedwarsaddon.utils.ScoreboardExtras;
import cn.mcyyt.sbedwarsaddon.utils.ScoreboardUtil;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ScoreBoard {

    private static final Pattern PLAN_PLACEHOLDER = Pattern.compile("\\{plan_[^{}]+}");

    private final Arena arena;
    private final Game game;
    @Getter
    private final Map<String, String> timer_placeholder;
    @Getter
    private final PlaceholderManager placeholderManager;
    private final Map<String, String> team_status;
    @Getter
    private final Map<String, String> plan_infos;
    private int title_index = 0;

    public ScoreBoard(Arena arena) {
        this.arena = arena;
        game = arena.getGame();
        placeholderManager = new PlaceholderManager(game);
        team_status = new HashMap<>();
        timer_placeholder = new HashMap<>();
        plan_infos = new HashMap<>();

        arena.getTasks().repeat(task -> updateScoreboard(), 0L, Config.scoreboard_interval);
    }

    private String getGameTime(int time) {
        return String.valueOf(time / 60);
    }

    public void updateScoreboard() {
        TimeTask timeline = arena.getTimeTask();
        if (!timeline.isDisplayPrepared()) return;

        int timeLeft = game.getTimeLeft();
        String gameName = game.getName();
        List<Player> players = game.getPlayers();
        PlayerGameStorage playerGameStorage = arena.getPlayerGameStorage();
        Map<String, String> healthTimes = timeline.healthCountdowns(timeLeft);
        Map<String, String> resourceTimes = timeline.resourceCountdowns(timeLeft);
        String deathModeTime = arena.getDeathMode().getDeathmode_time(timeLeft);
        String bedProtectionTime = arena.getNoBreakBed().getTime(timeLeft);
        String bowtime = arena.getWitherBow().getCountdown(timeLeft);
        long nextEventSeconds = timeline.secondsToNextEvent(timeLeft);
        String nextEventTime = nextEventSeconds < 0 ? "" : TimeTask.formatChineseCountdown(nextEventSeconds);
        String nextEventName = timeline.nextEventName(timeLeft);

        Collection<Team> teams = game.getTeams().values();
        Map<Team, String> teamSizes = new HashMap<>();
        Map<Team, String> teamBedStatuses = new HashMap<>();
        Map<Team, String> teamStatuses = new HashMap<>();
        int aliveTeams = 0;
        int remainingTeams = 0;
        for (Team team : teams) {
            int playersInTeam = team.getPlayers().size();
            boolean bedDestroyed = team.isDead(game);
            if (!bedDestroyed) aliveTeams++;
            if (playersInTeam != 0) remainingTeams++;

            String bedStatus = getTeamBedStatus(bedDestroyed, playersInTeam);
            teamSizes.put(team, String.valueOf(playersInTeam));
            teamBedStatuses.put(team, bedStatus);
            teamStatuses.put(team, getTeamStatusFormat(team, bedDestroyed, playersInTeam, bedStatus));
        }

        if (title_index >= Config.scoreboard_title.size()) {
            title_index = 0;
        }
        String formattedTime = Utils.getFormattedTimeLeft(timeLeft);
        String score_title = Config.scoreboard_title.isEmpty()
                ? "BedWars"
                : Config.scoreboard_title.get(title_index)
                .replace("{game}", gameName)
                .replace("{time}", formattedTime);
        title_index++;

        String teamCount = String.valueOf(teams.size());
        List<String> templates = Config.scoreboard_lines.getOrDefault(
                teamCount,
                Config.scoreboard_lines.getOrDefault("default", Arrays.asList("", "{team_status}", ""))
        );
        String[] preparedLines = prepareLines(templates);
        String aliveTeamCount = String.valueOf(aliveTeams);
        String remainingTeamCount = String.valueOf(remainingTeams);
        String online = String.valueOf(players.size());
        String alivePlayers = String.valueOf(players.stream().filter(player -> !game.isSpectator(player)).count());
        String date = new SimpleDateFormat(Config.date_format).format(new Date());
        String gameTime = getGameTime(timeLeft);

        for (Player player : players) {
            List<String> lines = new ArrayList<>();

            // 获取玩家队伍信息
            Team player_team = game.getPlayerTeam(player);
            String playerName = player.getName();
            String player_total_kills = playerGameStorage.getTotalKills(playerName) + "";
            String player_kills = playerGameStorage.getKills(playerName) + "";
            String player_final_kills = playerGameStorage.getFinalKills(playerName) + "";
            String player_dies = playerGameStorage.getDies(playerName) + "";
            String player_beds = playerGameStorage.getBeds(playerName) + "";
            String playerkillStreaks = playerGameStorage.getKillStreaks(playerName) + "";
            String playerHighestkillStreaks = playerGameStorage.getHighestKillStreak(playerName) + "";
            String player_team_color = "§f";
            String player_team_players = "";
            String player_team_name = "";
            String player_team_bed_status = "";

            if (player_team != null) {
                player_team_color = player_team.getChatColor() + "";
                player_team_players = teamSizes.get(player_team);
                player_team_name = player_team.getName();
                player_team_bed_status = teamBedStatuses.get(player_team);
            }

            for (int i = 0; i < preparedLines.length; i++) {
                String add_line = preparedLines[i];
                if (add_line == null) {
                    String template = templates.get(i);
                    for (Team team : teams) {
                        String you = player_team == team ? Config.scoreboard_you : "";
                        // scoreboard.team_lines.<队伍名> 可以单独覆盖这一队的整行
                        String override = Config.scoreboard_team_lines == null ? null
                                : Config.scoreboard_team_lines.get(team.getName());
                        if (override != null && !override.isEmpty()) {
                            lines.add(override
                                    .replace("{color}", team.getChatColor().toString())
                                    .replace("{team}", team.getName())
                                    .replace("{bed_status}", teamBedStatuses.get(team))
                                    .replace("{players}", teamSizes.get(team))
                                    .replace("{you}", you));
                        } else if (team_status.containsKey(team.getName())) {
                            lines.add(team_status.get(team.getName()).replace("{you}", you));
                        } else {
                            lines.add(template.replace("{team_status}", teamStatuses.get(team).replace("{you}", you)));
                        }
                    }
                } else {
                    // 变量替换
                    add_line = add_line.replace("{death_mode}", deathModeTime)
                            .replace("{remain_teams}", remainingTeamCount)
                            .replace("{alive_teams}", aliveTeamCount)
                            .replace("{alive_players}", alivePlayers)
                            .replace("{teams}", teamCount)
                            .replace("{color}", player_team_color)
                            .replace("{team_peoples}", player_team_players)
                            .replace("{player_name}", playerName)
                            .replace("{team}", player_team_name)
                            .replace("{beds}", player_beds)
                            .replace("{dies}", player_dies)
                            .replace("{deaths}", player_dies)
                            .replace("{totalkills}", player_total_kills)
                            .replace("{finalkills}", player_final_kills)
                            .replace("{kills}", player_kills)
                            .replace("{killstreaks}", playerkillStreaks)
                            .replace("{highestkillstreaks}", playerHighestkillStreaks)
                            .replace("{time}", gameTime)
                            .replace("{formattime}", formattedTime)
                            .replace("{next_event_time}", nextEventTime)
                            .replace("{next_event}", nextEventName)
                            .replace("{game}", gameName)
                            .replace("{date}", date)
                            .replace("{online}", online)
                            .replace("{bowtime}", bowtime)
                            .replace("{team_bed_status}", player_team_bed_status)
                            .replace("{no_break_bed}", bedProtectionTime);

                    // 生命等级
                    for (Map.Entry<String, String> entry : healthTimes.entrySet()) {
                        add_line = add_line.replace("{sethealthtime_" + entry.getKey() + "}", entry.getValue());
                    }

                    // 资源升级替换
                    for (Map.Entry<String, String> entry : resourceTimes.entrySet()) {
                        add_line = add_line.replace("{resource_upgrade_" + entry.getKey() + "}", entry.getValue());
                    }

                    // 游戏占位符替换
                    for (Map.Entry<String, Placeholder> entry : placeholderManager.getGamePlaceholder().entrySet()) {
                        add_line = add_line.replace(entry.getKey(), entry.getValue().onGamePlaceholderRequest(game));
                    }

                    // 队伍特定占位符替换
                    for (Team t : teams) {
                        String team_name = t.getName();
                        if (add_line.contains("{team_" + team_name + "_status}")) {
                            String stf = teamStatuses.get(t);
                            String you_indicator = player_team == t ? Config.scoreboard_you : "";
                            stf = stf.replace("{you}", you_indicator);
                            add_line = add_line.replace("{team_" + team_name + "_status}", stf);
                        }
                        if (add_line.contains("{team_" + team_name + "_bed_status}")) {
                            add_line = add_line.replace("{team_" + team_name + "_bed_status}", teamBedStatuses.get(t));
                        }
                        if (add_line.contains("{team_" + team_name + "_peoples}")) {
                            add_line = add_line.replace("{team_" + team_name + "_peoples}", teamSizes.get(t));
                        }
                    }

                    // 队伍占位符替换
                    if (player_team == null || !placeholderManager.getTeamPlaceholders().containsKey(player_team.getName())) {
                        for (Map<String, Placeholder> teamPlaceholders : placeholderManager.getTeamPlaceholders().values()) {
                            for (String placeholder : teamPlaceholders.keySet()) {
                                add_line = add_line.replace(placeholder, "");
                            }
                        }
                    } else {
                        for (Map.Entry<String, Placeholder> entry : placeholderManager.getTeamPlaceholder(player_team.getName()).entrySet()) {
                            add_line = add_line.replace(entry.getKey(), entry.getValue().onTeamPlaceholderRequest(player_team));
                        }
                    }

                    // 玩家占位符替换
                    if (placeholderManager.getPlayerPlaceholders().containsKey(playerName)) {
                        for (Map.Entry<String, Placeholder> entry : placeholderManager.getPlayerPlaceholder(playerName).entrySet()) {
                            add_line = add_line.replace(entry.getKey(), entry.getValue().onPlayerPlaceholderRequest(game, player));
                        }
                    } else {
                        for (Map<String, Placeholder> playerPlaceholders : placeholderManager.getPlayerPlaceholders().values()) {
                            for (String placeholder : playerPlaceholders.keySet()) {
                                add_line = add_line.replace(placeholder, "");
                            }
                        }
                    }

                    // 计时器占位符替换
                    for (Map.Entry<String, String> entry : timer_placeholder.entrySet()) {
                        add_line = add_line.replace(entry.getKey(), entry.getValue());
                    }

                    // {plan} 展开成"事件倒计时 + 阶段名"两行(格式可在 scoreboard.plan_format 配置)
                    if (add_line.contains("{plan}")) {
                        if (nextEventName != null && !nextEventName.isEmpty()) {
                            String planTime = Config.scoreboard_plan_time.replace("{next_event_time}", nextEventTime);
                            String planName = Config.scoreboard_plan_name.replace("{next_event}", nextEventName);
                            lines.add(ScoreboardExtras.expand(planTime, game, formattedTime, ""));
                            lines.add(ScoreboardExtras.expand(planName, game, formattedTime, ""));
                            lines.add("");
                        }
                        continue;
                    }

                    // 最终占位符处理
                    lines.add(ScoreboardExtras.expand(resolveMissingPlans(PlaceholderAPIUtil.setPlaceholders(player, add_line)), game, formattedTime, activePlanText(formattedTime)));
                }
            }

            // 设置计分板
            String title = PlaceholderAPIUtil.setPlaceholders(player, score_title);
            ScoreboardUtil.setGameScoreboard(player, title, lines, game);
        }
    }

    private String[] prepareLines(List<String> templates) {
        String randomEvent = arena.getRandomEventsManager().getNextEvent()
                .map(RandomEvents::getEventName)
                .orElse("");
        String[] prepared = new String[templates.size()];
        for (int i = 0; i < prepared.length; i++) {
            String line = templates.get(i);
            // Team status templates expand separately for each player's point of view.
            if (line.contains("{team_status}")) continue;
            for (Map.Entry<String, String> entry : plan_infos.entrySet()) {
                line = line.replace("{plan_" + entry.getKey() + "}", entry.getValue());
            }
            prepared[i] = line.replace("{randomevent}", randomEvent);
        }
        return prepared;
    }

    /**
     * 当前时间轴计划文本, 供 {plan} 使用.
     * planinfo 里通常写两行: plan_1 是事件名, plan_2 是倒计时占位符,
     * 这里把它们拼成一行, 例如 "血量提升I级 12:34".
     */
    private String activePlanText(String formattedTime) {
        if (plan_infos.isEmpty()) {
            return "";
        }
        List<String> keys = new ArrayList<>(plan_infos.keySet());
        Collections.sort(keys);
        StringBuilder text = new StringBuilder();
        for (String key : keys) {
            String value = plan_infos.get(key);
            if (value == null || value.isEmpty()) {
                continue;
            }
            if (text.length() > 0) {
                text.append(' ');
            }
            text.append(value);
        }
        String result = text.toString();
        // planinfo 里可以写 {plan_timer_编号} / {formattime}, 这里补上替换
        for (Map.Entry<String, String> entry : timer_placeholder.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        result = result.replace("{formattime}", formattedTime == null ? "" : formattedTime);
        return result;
    }

    private String resolveMissingPlans(String line) {
        if (!line.contains("{plan_")) return line;
        Matcher matcher = PLAN_PLACEHOLDER.matcher(line);
        StringBuffer resolved = new StringBuffer(line.length());
        while (matcher.find()) {
            String token = matcher.group();
            String value = "";
            if (token.startsWith("{plan_timer_sec_")) {
                value = "0";
            } else if (token.startsWith("{plan_timer_")) {
                value = "0:00";
            }
            matcher.appendReplacement(resolved, value);
        }
        return matcher.appendTail(resolved).toString();
    }

    private String getTeamBedStatus(boolean bedDestroyed, int playersInTeam) {
        if (bedDestroyed) return Config.scoreboard_team_bed_status_bed_destroyed;
        return playersInTeam == 0 ? Config.scoreboard_team_bed_status_bed_alive_empty
                : Config.scoreboard_team_bed_status_bed_alive;
    }

    private String getTeamStatusFormat(Team team, boolean bedDestroyed, int playersInTeam, String bedStatus) {
        String status;
        if (bedDestroyed) {
            status = playersInTeam == 0 ? Config.scoreboard_team_status_format_team_dead
                    : Config.scoreboard_team_status_format_bed_destroyed;
        } else {
            status = playersInTeam == 0 ? Config.scoreboard_team_status_format_bed_alive_empty
                    : Config.scoreboard_team_status_format_bed_alive;
        }
        String color = team.getChatColor().name();
        String name = team.getName();
        return status.replace("{bed_status}", bedStatus)
                .replace("{color}", team.getChatColor().toString())
                .replace("{color_initials}", color.substring(0, 1))
                .replace("{color_name}", Utils.upperInitials(color))
                .replace("{players}", String.valueOf(playersInTeam))
                .replace("{team_initials}", name.substring(0, 1))
                .replace("{team}", name);
    }
}
