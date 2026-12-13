package cn.mcyyt.sbedwarsaddon.utils;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.Team;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.config.Config;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;

import java.text.DecimalFormat;
import java.util.*;

public class ScoreboardUtil {

    private static final int MAX_TITLE_LENGTH = 32;
    private static final int MAX_TEAM_DISPLAY_NAME_LENGTH = 32;
    private static final int MAX_LINE_LENGTH = 40;
    private static final int SIDEBAR_SLOT_COUNT = 15;
    private static final int MAX_SCORE = 16;

    private static final DecimalFormat HEALTH_FORMAT = new DecimalFormat("##");

    @Getter
    private static final Map<UUID, Scoreboard> scoreboards = new HashMap<>();
    private static final Map<UUID, Map<UUID, Integer>> playerHealth = new HashMap<>();

    public static void removePlayer(Player player) {
        UUID uid = player.getUniqueId();
        scoreboards.remove(uid);
        playerHealth.remove(uid);
        player.setPlayerListName(null);
    }

    public static void setLobbyScoreboard(Player player, String title, List<String> lines, Game game) {
        String[] elements = toElementArray(title, lines);
        Scoreboard scoreboard = ensureScoreboard(player, "bwsba-lobby");

        try {
            updateObjective(scoreboard, "bwsba-lobby", elements);

            if (game != null) {
                setupTeams(scoreboard, game, null);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void setGameScoreboard(Player player, String title, List<String> lines, Game game) {
        UUID uid = player.getUniqueId();
        boolean existed = scoreboards.containsKey(uid);
        Scoreboard scoreboard = scoreboards.computeIfAbsent(uid, k -> Bukkit.getScoreboardManager().getNewScoreboard());

        String[] elements = toElementArray(title, lines);

        try {
            if (scoreboard.getObjective("bwsba-game") == null) {
                scoreboard.registerNewObjective("bwsba-game", "dummy");
                scoreboard.getObjective("bwsba-game").setDisplaySlot(DisplaySlot.SIDEBAR);
            }

            boolean needInitPackets = !existed
                    && (player.getScoreboard() == null || !player.getScoreboard().equals(scoreboard));
            if (needInitPackets) {
                sendShowHealthPacket(player);
            }

            updateObjective(scoreboard, "bwsba-game", elements);

            // 发送血量值数据包
            sendHealthUpdates(player, scoreboard, game);

            Team playerTeam = game.getPlayerTeam(player);
            List<UUID> invisiblePlayers = Main.getInstance()
                    .getArenaManager()
                    .getArena(game.getName())
                    .getInvisiblePlayers();

            setupTeams(scoreboard, game, player);
            hideInvisiblePlayerTag(player, playerTeam, game, invisiblePlayers);

            if (player.getScoreboard() == null || !player.getScoreboard().equals(scoreboard)) {
                player.setScoreboard(scoreboard);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Scoreboard ensureScoreboard(Player player, String objectiveName) {
        Scoreboard scoreboard = player.getScoreboard();
        boolean needNew = scoreboard == null
                || scoreboard == Bukkit.getScoreboardManager().getMainScoreboard()
                || scoreboard.getObjectives().size() != 1;
        if (needNew) {
            scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
            player.setScoreboard(scoreboard);
        }
        if (scoreboard.getObjective(objectiveName) == null) {
            scoreboard.registerNewObjective(objectiveName, "dummy");
            scoreboard.getObjective(objectiveName).setDisplaySlot(DisplaySlot.SIDEBAR);
        }
        return scoreboard;
    }

    /**
     * 更新侧边栏 Objective 的标题和条目，同时清理过期条目
     */
    private static void updateObjective(Scoreboard scoreboard, String objectiveName, String[] elements) {
        org.bukkit.scoreboard.Objective objective = scoreboard.getObjective(DisplaySlot.SIDEBAR);
        objective.setDisplayName(elements[0]);

        // 需要保留的条目集合，用于后续清理
        Set<String> keepEntries = new LinkedHashSet<>();

        for (int i = 1; i < elements.length; i++) {
            if (elements[i] == null) continue;

            int score = MAX_SCORE - i;
            keepEntries.add(elements[i]);

            if (objective.getScore(elements[i]).getScore() != score) {
                objective.getScore(elements[i]).setScore(score);
                // 移除同一分数槽位的旧条目
                for (String entry : new HashSet<>(scoreboard.getEntries())) {
                    if (!entry.equals(elements[i])
                            && objective.getScore(entry).getScore() == score) {
                        scoreboard.resetScores(entry);
                    }
                }
            }
        }

        // 清理不在新列表中的残留条目
        for (String entry : new HashSet<>(scoreboard.getEntries())) {
            if (!keepEntries.contains(entry)) {
                scoreboard.resetScores(entry);
            }
        }
    }

    /* ====================================================================== */
    /*  队伍管理                                                               */
    /* ====================================================================== */

    /**
     * 为 Scoreboard 注册/更新所有队伍信息
     *
     * @param viewer 可以为 null（大厅计分板场景）
     */
    private static void setupTeams(Scoreboard scoreboard, Game game, Player viewer) {
        Team viewerTeam = viewer != null ? game.getPlayerTeam(viewer) : null;
        List<UUID> invisiblePlayers = viewer != null
                ? Main.getInstance().getArenaManager().getArena(game.getName()).getInvisiblePlayers()
                : Collections.emptyList();

        for (Team team : game.getTeams().values()) {
            String teamName = game.getName() + ":" + team.getName();
            org.bukkit.scoreboard.Team scoreTeam = scoreboard.getTeam(teamName);
            if (scoreTeam == null) {
                scoreTeam = scoreboard.registerNewTeam(teamName);
            }

            String displayName = teamDisplayName(team.getName());
            if (!displayName.equals(scoreTeam.getDisplayName())) {
                scoreTeam.setDisplayName(displayName);
            }

            scoreTeam.setAllowFriendlyFire(BedwarsRel.getInstance().getConfig().getBoolean("friendlyfire"));
            if (Config.disable_collision) {
                try {
                    scoreTeam.setOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE,
                            org.bukkit.scoreboard.Team.OptionStatus.NEVER);
                } catch (Throwable ignored) {
                }
            }
            applyTeamText(scoreTeam, team);

            for (Player pl : team.getPlayers()) {
                if (!scoreTeam.hasPlayer(pl)) {
                    // 游戏模式下隐藏隐身玩家
                    if (viewer == null
                            || !invisiblePlayers.contains(pl.getUniqueId())
                            || (viewerTeam != null && viewerTeam.getPlayers().contains(pl))) {
                        scoreTeam.addPlayer(pl);
                    }
                }
                updatePlayerListName(pl, team);
            }
        }
    }

    private static String teamDisplayName(String name) {
        if (name.length() <= MAX_TEAM_DISPLAY_NAME_LENGTH) return name;

        int end = MAX_TEAM_DISPLAY_NAME_LENGTH;
        if (Character.isSurrogatePair(name.charAt(end - 1), name.charAt(end))) {
            end--;
        }
        return name.substring(0, end);
    }

    /**
     * 隐藏隐身玩家的名牌
     */
    private static void hideInvisiblePlayerTag(Player player, Team playerTeam,
                                               Game game, List<UUID> invisiblePlayers) {
        if (playerTeam == null || !invisiblePlayers.contains(player.getUniqueId())) return;

        for (Team team : game.getTeams().values()) {
            if (team.getName().equals(playerTeam.getName())) continue;
            for (Player pl : team.getPlayers()) {
                for (org.bukkit.scoreboard.Team st : pl.getScoreboard().getTeams()) {
                    st.removePlayer(player);
                }
            }
        }
    }

    /* ====================================================================== */
    /*  血量显示                                                               */
    /* ====================================================================== */

    public static void sendShowHealthPacket(Player player) {
        ProtocolManager pm = ProtocolLibrary.getProtocolManager();

        if (Config.tab_health) {
            sendObjectivePacket(pm, player, "bwsba-game-list", 0, 0);
        }
        if (Config.tag_health) {
            sendObjectivePacket(pm, player, "bwsba-game-name", 0, 2);
            sendObjectiveIconPacket(pm, player, "bwsba-game-name");
        }
    }

    public static void sendHealthValuePacket(Player viewer, Player target, int value) {
        ProtocolManager pm = ProtocolLibrary.getProtocolManager();

        if (Config.tab_health) {
            sendScorePacket(pm, viewer, target.getName(), "bwsba-game-list", value);
        }
        if (Config.tag_health) {
            sendScorePacket(pm, viewer, target.getName(), "bwsba-game-name", value);
        }
    }

    private static void sendHealthUpdates(Player player, Scoreboard scoreboard, Game game) {
        Map<UUID, Integer> map = playerHealth.computeIfAbsent(
                player.getUniqueId(), k -> new HashMap<>());

        for (Player pl : game.getPlayers()) {
            int health = Integer.parseInt(HEALTH_FORMAT.format(pl.getHealth()));
            UUID plUid = pl.getUniqueId();
            if (!Objects.equals(map.get(plUid), health)) {
                sendHealthValuePacket(player, pl, health);
                map.put(plUid, health);
            }
        }
    }

    /* ====================================================================== */
    /*  Packet 发送工具                                                        */
    /* ====================================================================== */

    private static void sendObjectivePacket(ProtocolManager pm, Player player,
                                            String name, int mode, int slot) {
        try {
            PacketContainer create = pm.createPacket(PacketType.Play.Server.SCOREBOARD_OBJECTIVE);
            create.getIntegers().write(0, mode);
            create.getStrings().write(0, name);
            create.getStrings().write(1, name);
            pm.sendServerPacket(player, create);

            PacketContainer display = pm.createPacket(PacketType.Play.Server.SCOREBOARD_DISPLAY_OBJECTIVE);
            display.getIntegers().write(0, slot);
            display.getStrings().write(0, name);
            pm.sendServerPacket(player, display);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void sendObjectiveIconPacket(ProtocolManager pm, Player player, String name) {
        try {
            PacketContainer icon = pm.createPacket(PacketType.Play.Server.SCOREBOARD_OBJECTIVE);
            icon.getIntegers().write(0, 2);
            icon.getStrings().write(0, name);
            icon.getStrings().write(1, "\u00A74\u2764"); // §4❤
            pm.sendServerPacket(player, icon);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void sendScorePacket(ProtocolManager pm, Player player,
                                        String target, String objective, int value) {
        try {
            PacketContainer packet = pm.createPacket(PacketType.Play.Server.SCOREBOARD_SCORE);
            packet.getIntegers().write(0, value);
            packet.getStrings().write(0, target);
            packet.getStrings().write(1, objective);
            pm.sendServerPacket(player, packet);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 统一的队伍颜色/名称占位符替换
     */
    private static String buildTeamText(String template, Team team) {
        if (template == null || template.isEmpty()) return "";
        return template
                .replace("{color}", team.getChatColor() + "")
                .replace("{color_initials}", team.getChatColor().name().substring(0, 1))
                .replace("{color_name}", upperInitials(team.getChatColor().name()))
                .replace("{team_initials}", team.getName().substring(0, 1))
                .replace("{team}", team.getName());
    }

    private static void applyTeamText(org.bukkit.scoreboard.Team scoreTeam, Team team) {
        if (!Config.playertag_prefix.isEmpty()) {
            scoreTeam.setPrefix(buildTeamText(Config.playertag_prefix, team));
        }
        if (!Config.playertag_suffix.isEmpty()) {
            scoreTeam.setSuffix(buildTeamText(Config.playertag_suffix, team));
        }
    }

    private static void updatePlayerListName(Player player, Team team) {
        String prefix = Config.playerlist_prefix.isEmpty() ? ""
                : ColorUtil.color(PlaceholderAPIUtil.setPlaceholders(player,
                buildTeamText(Config.playerlist_prefix, team)));

        String suffix = Config.playerlist_suffix.isEmpty() ? ""
                : ColorUtil.color(PlaceholderAPIUtil.setPlaceholders(player,
                buildTeamText(Config.playerlist_suffix, team)));

        String newName = prefix + player.getName() + suffix;
        if (!newName.equals(player.getPlayerListName())) {
            player.setPlayerListName(newName);
        }
    }

    /**
     * 为侧边栏构建元素数组：[title, line0, line1, ...]
     * 保证每行唯一（通过追加 §r 去重），并补齐到 15 行
     */
    private static String[] toElementArray(String title, List<String> lines) {
        if (title == null) title = "BedWars";
        if (title.length() > MAX_TITLE_LENGTH) title = title.substring(0, MAX_TITLE_LENGTH);

        List<String> unique = buildUniqueLines(lines);

        // 不足 15 行时在头部补 null
        int padding = SIDEBAR_SLOT_COUNT - unique.size();
        for (int i = 0; i < padding; i++) {
            unique.add(0, null);
        }

        String[] result = new String[unique.size() + 1];
        result[0] = title;
        for (int i = 0; i < unique.size(); i++) {
            result[i + 1] = unique.get(i);
        }
        return result;
    }

    private static List<String> buildUniqueLines(List<String> lines) {
        Set<String> seen = new LinkedHashSet<>();
        List<String> result = new ArrayList<>(lines.size());

        for (String line : lines) {
            String l = line;
            if (l != null && l.length() > MAX_LINE_LENGTH) {
                l = l.substring(0, MAX_LINE_LENGTH);
            }
            while (l != null && seen.contains(l)) {
                l += "§r";
            }
            seen.add(l);
            result.add(l);
        }
        return result;
    }

    private static String upperInitials(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
}