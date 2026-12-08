package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.events.BedwarsPlayerJoinedEvent;
import io.github.bedwarsrel.events.BedwarsPlayerJoinedTeamEvent;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import io.github.bedwarsrel.game.Team;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.PlaceholderAPIUtil;
import cn.mcyyt.sbedwarsaddon.utils.ScoreboardExtras;
import cn.mcyyt.sbedwarsaddon.utils.ScoreboardUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitRunnable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class LobbyScoreBoard implements Listener {

    private String title = "";

    public LobbyScoreBoard() {
        new BukkitRunnable() {
            int tc = 0;

            @Override
            public void run() {
                title = Config.lobby_scoreboard_title.get(tc);
                tc++;
                if (tc >= Config.lobby_scoreboard_title.size()) {
                    tc = 0;
                }
            }
        }.runTaskTimer(Main.getInstance(), 0L, Config.lobby_scoreboard_interval);
    }

    @EventHandler
    public void onJoined(BedwarsPlayerJoinedEvent e) {
        if (!Config.lobby_scoreboard_enabled) {
            return;
        }
        Game game = e.getGame();
        Player player = e.getPlayer();
        updateScoreboard(player, game);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline() && game.getPlayers().contains(player) && game.getState() == GameState.WAITING) {
                    updateScoreboard(player, game);
                } else {
                    this.cancel();
                }
            }
        }.runTaskTimer(Main.getInstance(), 0L, Config.scoreboard_interval);
    }

    @EventHandler
    public void onPlayerSelTeam(BedwarsPlayerJoinedTeamEvent event) {
        Player player = event.getPlayer();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game != null) {
            updateScoreboard(player, game);
        }
    }

    private void updateScoreboard(Player player, Game game) {
        BedwarsRel.getInstance().getConfig().set("lobby-scoreboard.title", title);
        ScoreboardUtil.setLobbyScoreboard(player, title.replace("{game}", game.getName()), getLines(player, game), game);
        cn.mcyyt.sbedwarsaddon.listener.EventListener.syncLobbyTeamWool(player, game);
    }

    private List<String> getLines(Player player, Game game) {
        List<String> lines = new ArrayList<>();
        String state = Config.lobby_scoreboard_state_waiting_moreplayers;
        String countdown = "";

        int needplayers = game.getMinPlayers() - game.getPlayers().size();
        needplayers = Math.max(needplayers, 0);

        int teamsWithPlayers = 0;
        for (Team t : game.getTeams().values()) {
            if (!t.getPlayers().isEmpty()) {
                teamsWithPlayers++;
            }
        }
        int needteams = Math.max(2 - teamsWithPlayers, 0);

        // 未满人时不进入倒计时状态: 显示"还需 X 人"; 满人之后才开始 00:00 形式的倒计时
        int needplayersForStatus = game.getMinPlayers() - game.getPlayers().size();
        needplayersForStatus = Math.max(needplayersForStatus, 0);

        if (game.getLobbyCountdown() != null && (game.hasEnoughPlayers() || needplayersForStatus <= 0)) {
            state = Config.lobby_scoreboard_state_countdown;
            int lobbytime = game.getLobbyCountdown().getLobbytime();
            int counter = game.getLobbyCountdown().getCounter() + 1;
            counter = Math.min(counter, lobbytime);
            counter = Math.max(counter, 0);
            countdown = formatClock(counter);
        } else if (game.hasEnoughPlayers() && !game.hasEnoughTeams()) {
            state = Config.lobby_scoreboard_state_waiting_moreteams;
        } else {
            state = Config.lobby_scoreboard_state_waiting_moreplayers
                    .replace("{needplayers}", needplayersForStatus + "")
                    .replace("{needteams}", needteams + "");
        }

        String team_name = "";
        String team_color = "";
        String team_initials = "";
        String player_team_players = "";
        Team team = game.getPlayerTeam(player);
        if (team != null) {
            team_name = team.getName();
            team_color = team.getChatColor().toString();
            team_initials = team.getChatColor().name().substring(0, 1);
            player_team_players = game.getPlayerTeam(player).getPlayers().size() + "";
        }

        for (String li : Config.lobby_scoreboard_lines) {
            String l = li
                    .replace("{date}", new SimpleDateFormat(Config.date_format).format(new Date()))
                    .replace("{state}", state)
                    .replace("{game}", game.getName())
                    .replace("{players}", game.getPlayers().size() + "")
                    .replace("{maxplayers}", game.getMaxPlayers() + "")
                    .replace("{minplayers}", game.getMinPlayers() + "")
                    .replace("{needplayers}", needplayers + "")
                    .replace("{needteams}", needteams + "")
                    .replace("{countdown}", countdown)
                    .replace("{team}", team_name)
                    .replace("{color}", team_color)
                    .replace("{team_initials}", team_initials)
                    .replace("{team_peoples}", player_team_players);
            String status = !countdown.isEmpty() ? countdown : state;
            l = ScoreboardExtras.expand(l, game, status, "");
            l = PlaceholderAPIUtil.setPlaceholders(player, l);
            lines.add(getQuellLine(lines, l));
        }
        return lines;
    }

    /** 倒计时格式: 00:05 (分:秒, 补零). */
    private String formatClock(int seconds) {
        int safe = Math.max(0, seconds);
        return String.format("%02d:%02d", safe / 60, safe % 60);
    }

    private String getQuellLine(List<String> lines, String line) {
        String l = line;
        while (true) {
            if (!lines.contains(l)) {
                return l;
            }
            l += "§r";
        }
    }
}
