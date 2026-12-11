package cn.mcyyt.sbedwarsaddon.statistics;

import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.storage.PlayerGameStorage;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.Team;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 玩家战绩统计管理器：
 * - 支持 YAML (plugins/SBedwarsAddon/database/stats.yml) 与 MySQL 双后端
 * - 结算时记录击杀、最终击杀、死亡、拆床、胜负、最高连杀与积分
 * - 向玩家发送 BedwarsRel 风格的局末战绩结算面板（含增量对比）
 */
public class StatisticsManager {

    private final Map<UUID, PlayerStatistic> cache = new ConcurrentHashMap<>();
    private final Object yamlLock = new Object();

    private boolean useMysql = false;
    private File yamlFile;
    private YamlConfiguration yamlConfig;
    private String jdbcUrl;

    public void initialize() {
        cache.clear();
        useMysql = false;
        if (!Config.statistics_enabled) {
            return;
        }
        String type = Config.statistics_type == null ? "yaml" : Config.statistics_type.trim().toLowerCase(Locale.ROOT);
        if ("mysql".equals(type) || "database".equals(type)) {
            if (initMysql()) {
                useMysql = true;
                Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] §a战绩统计已启用 (MySQL: " + Config.statistics_mysql_host + ":" + Config.statistics_mysql_port + "/" + Config.statistics_mysql_database + ")");
                return;
            }
            Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] §cMySQL 连接失败，已自动回退到 YAML 存储！");
        }
        initYaml();
        Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] §a战绩统计已启用 (YAML: database/stats.yml)");
    }

    public void shutdown() {
        if (!Config.statistics_enabled) {
            return;
        }
        if (!useMysql && yamlConfig != null && yamlFile != null) {
            saveYamlSync();
        }
    }

    private void initYaml() {
        File dbFolder = new File(Main.getInstance().getDataFolder(), "database");
        if (!dbFolder.exists()) {
            dbFolder.mkdirs();
        }
        yamlFile = new File(dbFolder, "stats.yml");
        if (!yamlFile.exists()) {
            try {
                yamlFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        yamlConfig = YamlConfiguration.loadConfiguration(yamlFile);
    }

    private boolean initMysql() {
        try {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException ignored) {
                Class.forName("com.mysql.jdbc.Driver");
            }
            String params = "useUnicode=true&characterEncoding=UTF-8&autoReconnect=true&useSSL=" + Config.statistics_mysql_use_ssl;
            jdbcUrl = "jdbc:mysql://" + Config.statistics_mysql_host + ":" + Config.statistics_mysql_port
                    + "/" + Config.statistics_mysql_database + "?" + params;
            String table = safeTableName(Config.statistics_mysql_table);
            String sql = "CREATE TABLE IF NOT EXISTS `" + table + "` ("
                    + "`uuid` VARCHAR(36) NOT NULL PRIMARY KEY,"
                    + "`name` VARCHAR(64) NOT NULL DEFAULT '',"
                    + "`kills` INT NOT NULL DEFAULT 0,"
                    + "`final_kills` INT NOT NULL DEFAULT 0,"
                    + "`deaths` INT NOT NULL DEFAULT 0,"
                    + "`destroyed_beds` INT NOT NULL DEFAULT 0,"
                    + "`wins` INT NOT NULL DEFAULT 0,"
                    + "`loses` INT NOT NULL DEFAULT 0,"
                    + "`highest_kill_streak` INT NOT NULL DEFAULT 0,"
                    + "`score` INT NOT NULL DEFAULT 0"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
            try (Connection conn = openConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.executeUpdate();
            }
            return true;
        } catch (Throwable e) {
            Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] §c初始化 MySQL 统计表失败: " + e.getMessage());
            return false;
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, Config.statistics_mysql_username, Config.statistics_mysql_password);
    }

    private static String safeTableName(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "sbw_stats_players";
        }
        return raw.replaceAll("[^a-zA-Z0-9_]", "");
    }

    public PlayerStatistic getStatistic(UUID uuid, String name) {
        if (uuid == null) {
            return null;
        }
        PlayerStatistic cached = cache.get(uuid);
        if (cached != null) {
            if (name != null && !name.isEmpty() && !name.equals(cached.getName())) {
                cached.setName(name);
            }
            return cached;
        }
        PlayerStatistic loaded = useMysql ? loadFromMysql(uuid, name) : loadFromYaml(uuid, name);
        cache.put(uuid, loaded);
        return loaded;
    }

    public PlayerStatistic findStatisticByName(String playerName) {
        if (playerName == null || playerName.trim().isEmpty()) {
            return null;
        }
        Player online = Bukkit.getPlayerExact(playerName);
        if (online != null) {
            return getStatistic(online.getUniqueId(), online.getName());
        }
        for (PlayerStatistic stat : cache.values()) {
            if (playerName.equalsIgnoreCase(stat.getName())) {
                return stat;
            }
        }
        if (useMysql) {
            PlayerStatistic loaded = loadFromMysqlByName(playerName);
            if (loaded != null) {
                cache.put(loaded.getUuid(), loaded);
                return loaded;
            }
        } else if (yamlConfig != null) {
            ConfigurationSection root = yamlConfig.getConfigurationSection("stats");
            if (root != null) {
                for (String key : root.getKeys(false)) {
                    String n = root.getString(key + ".name", "");
                    if (playerName.equalsIgnoreCase(n)) {
                        try {
                            UUID uuid = UUID.fromString(key);
                            return getStatistic(uuid, n);
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                }
            }
        }
        @SuppressWarnings("deprecation")
        OfflinePlayer offline = Bukkit.getOfflinePlayer(playerName);
        if (offline != null && offline.hasPlayedBefore()) {
            return getStatistic(offline.getUniqueId(), offline.getName());
        }
        return null;
    }

    private PlayerStatistic loadFromYaml(UUID uuid, String name) {
        PlayerStatistic stat = new PlayerStatistic(uuid, name);
        synchronized (yamlLock) {
            if (yamlConfig == null) {
                return stat;
            }
            String base = "stats." + uuid.toString() + ".";
            if (yamlConfig.contains("stats." + uuid.toString())) {
                String savedName = yamlConfig.getString(base + "name", "");
                if ((name == null || name.isEmpty()) && savedName != null) {
                    stat.setName(savedName);
                }
                stat.setKills(yamlConfig.getInt(base + "kills", 0));
                stat.setFinalKills(yamlConfig.getInt(base + "final_kills", 0));
                stat.setDeaths(yamlConfig.getInt(base + "deaths", 0));
                stat.setDestroyedBeds(yamlConfig.getInt(base + "destroyed_beds", 0));
                stat.setWins(yamlConfig.getInt(base + "wins", 0));
                stat.setLoses(yamlConfig.getInt(base + "loses", 0));
                stat.setHighestKillStreak(yamlConfig.getInt(base + "highest_kill_streak", 0));
                stat.setScore(yamlConfig.getInt(base + "score", 0));
            }
        }
        return stat;
    }

    private PlayerStatistic loadFromMysql(UUID uuid, String name) {
        PlayerStatistic stat = new PlayerStatistic(uuid, name);
        String table = safeTableName(Config.statistics_mysql_table);
        String sql = "SELECT name, kills, final_kills, deaths, destroyed_beds, wins, loses, highest_kill_streak, score "
                + "FROM `" + table + "` WHERE `uuid` = ?;";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String savedName = rs.getString("name");
                    if ((name == null || name.isEmpty()) && savedName != null) {
                        stat.setName(savedName);
                    }
                    stat.setKills(rs.getInt("kills"));
                    stat.setFinalKills(rs.getInt("final_kills"));
                    stat.setDeaths(rs.getInt("deaths"));
                    stat.setDestroyedBeds(rs.getInt("destroyed_beds"));
                    stat.setWins(rs.getInt("wins"));
                    stat.setLoses(rs.getInt("loses"));
                    stat.setHighestKillStreak(rs.getInt("highest_kill_streak"));
                    stat.setScore(rs.getInt("score"));
                }
            }
        } catch (Throwable e) {
            Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] §c读取 MySQL 战绩失败: " + e.getMessage());
        }
        return stat;
    }

    private PlayerStatistic loadFromMysqlByName(String playerName) {
        String table = safeTableName(Config.statistics_mysql_table);
        String sql = "SELECT uuid, name, kills, final_kills, deaths, destroyed_beds, wins, loses, highest_kill_streak, score "
                + "FROM `" + table + "` WHERE LOWER(`name`) = LOWER(?) LIMIT 1;";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, playerName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    PlayerStatistic stat = new PlayerStatistic(uuid, rs.getString("name"));
                    stat.setKills(rs.getInt("kills"));
                    stat.setFinalKills(rs.getInt("final_kills"));
                    stat.setDeaths(rs.getInt("deaths"));
                    stat.setDestroyedBeds(rs.getInt("destroyed_beds"));
                    stat.setWins(rs.getInt("wins"));
                    stat.setLoses(rs.getInt("loses"));
                    stat.setHighestKillStreak(rs.getInt("highest_kill_streak"));
                    stat.setScore(rs.getInt("score"));
                    return stat;
                }
            }
        } catch (Throwable e) {
            Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] §c按名称查询 MySQL 战绩失败: " + e.getMessage());
        }
        return null;
    }

    public void saveStatisticAsync(PlayerStatistic stat) {
        if (!Config.statistics_enabled || stat == null || stat.getUuid() == null) {
            return;
        }
        final UUID uuid = stat.getUuid();
        final String name = stat.getName();
        final int kills = stat.getKills();
        final int finalKills = stat.getFinalKills();
        final int deaths = stat.getDeaths();
        final int beds = stat.getDestroyedBeds();
        final int wins = stat.getWins();
        final int loses = stat.getLoses();
        final int highestStreak = stat.getHighestKillStreak();
        final int score = stat.getScore();

        Bukkit.getScheduler().runTaskAsynchronously(Main.getInstance(), () -> {
            if (useMysql) {
                saveToMysql(uuid, name, kills, finalKills, deaths, beds, wins, loses, highestStreak, score);
            } else {
                saveToYaml(uuid, name, kills, finalKills, deaths, beds, wins, loses, highestStreak, score);
            }
        });
    }

    private void saveToYaml(UUID uuid, String name, int kills, int finalKills, int deaths,
                            int beds, int wins, int loses, int highestStreak, int score) {
        synchronized (yamlLock) {
            if (yamlConfig == null || yamlFile == null) {
                return;
            }
            String base = "stats." + uuid.toString() + ".";
            yamlConfig.set(base + "name", name);
            yamlConfig.set(base + "kills", kills);
            yamlConfig.set(base + "final_kills", finalKills);
            yamlConfig.set(base + "deaths", deaths);
            yamlConfig.set(base + "destroyed_beds", beds);
            yamlConfig.set(base + "wins", wins);
            yamlConfig.set(base + "loses", loses);
            yamlConfig.set(base + "highest_kill_streak", highestStreak);
            yamlConfig.set(base + "score", score);
            saveYamlSync();
        }
    }

    private void saveYamlSync() {
        synchronized (yamlLock) {
            if (yamlConfig == null || yamlFile == null) {
                return;
            }
            try {
                yamlConfig.save(yamlFile);
            } catch (IOException e) {
                Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] §c保存 YAML 战绩失败: " + e.getMessage());
            }
        }
    }

    private void saveToMysql(UUID uuid, String name, int kills, int finalKills, int deaths,
                             int beds, int wins, int loses, int highestStreak, int score) {
        String table = safeTableName(Config.statistics_mysql_table);
        String sql = "INSERT INTO `" + table + "` "
                + "(`uuid`, `name`, `kills`, `final_kills`, `deaths`, `destroyed_beds`, `wins`, `loses`, `highest_kill_streak`, `score`) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "`name` = VALUES(`name`), "
                + "`kills` = VALUES(`kills`), "
                + "`final_kills` = VALUES(`final_kills`), "
                + "`deaths` = VALUES(`deaths`), "
                + "`destroyed_beds` = VALUES(`destroyed_beds`), "
                + "`wins` = VALUES(`wins`), "
                + "`loses` = VALUES(`loses`), "
                + "`highest_kill_streak` = VALUES(`highest_kill_streak`), "
                + "`score` = VALUES(`score`);";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, name == null ? "" : name);
            ps.setInt(3, kills);
            ps.setInt(4, finalKills);
            ps.setInt(5, deaths);
            ps.setInt(6, beds);
            ps.setInt(7, wins);
            ps.setInt(8, loses);
            ps.setInt(9, highestStreak);
            ps.setInt(10, score);
            ps.executeUpdate();
        } catch (Throwable e) {
            Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] §c保存 MySQL 战绩失败: " + e.getMessage());
        }
    }

    /**
     * 游戏结束时结算并保存本局所有参与玩家的持久化统计，同时发送 BedwarsRel 风格的局末统计面板。
     */
    public void recordGameOver(Arena arena, Team winner) {
        if (!Config.statistics_enabled || arena == null) {
            return;
        }
        PlayerGameStorage storage = arena.getPlayerGameStorage();
        Game game = arena.getGame();
        if (storage == null || game == null) {
            return;
        }

        // 收集所有参与过本局的玩家(在线玩家 + playerNameTeams 记录过的玩家)
        Map<String, UUID> participants = new HashMap<>();
        for (Player p : game.getPlayers()) {
            if (p != null) {
                participants.put(p.getName(), p.getUniqueId());
            }
        }
        for (Map.Entry<String, UUID> entry : arena.getPlayerNameUuids().entrySet()) {
            participants.putIfAbsent(entry.getKey(), entry.getValue());
        }

        Set<String> processed = new HashSet<>();
        for (Map.Entry<String, UUID> entry : participants.entrySet()) {
            String playerName = entry.getKey();
            UUID uuid = entry.getValue();
            if (uuid == null || !processed.add(playerName)) {
                continue;
            }

            PlayerStatistic stat = getStatistic(uuid, playerName);
            double oldKD = stat.getKD();

            int deltaKills = storage.getKills(playerName);
            int deltaFinalKills = storage.getFinalKills(playerName);
            int deltaTotalKills = deltaKills + deltaFinalKills;
            int deltaDeaths = storage.getDies(playerName);
            int deltaBeds = storage.getBeds(playerName);
            int matchHighestStreak = storage.getHighestKillStreak(playerName);

            Team team = arena.getPlayerNameTeams().get(playerName);
            if (team == null) {
                Player online = Bukkit.getPlayer(uuid);
                if (online != null) {
                    team = game.getPlayerTeam(online);
                }
            }
            int deltaWins = 0;
            int deltaLoses = 0;
            if (winner != null && team != null) {
                if (winner.getName().equals(team.getName())) {
                    deltaWins = 1;
                } else {
                    deltaLoses = 1;
                }
            }

            int deltaScore = deltaKills * Config.statistics_score_kill
                    + deltaFinalKills * Config.statistics_score_final_kill
                    + deltaBeds * Config.statistics_score_bed_destroy
                    + deltaWins * Config.statistics_score_win
                    + deltaLoses * Config.statistics_score_lose
                    + deltaDeaths * Config.statistics_score_die;

            // 更新累计统计
            stat.setName(playerName);
            stat.setKills(stat.getKills() + deltaKills);
            stat.setFinalKills(stat.getFinalKills() + deltaFinalKills);
            stat.setDeaths(stat.getDeaths() + deltaDeaths);
            stat.setDestroyedBeds(stat.getDestroyedBeds() + deltaBeds);
            stat.setWins(stat.getWins() + deltaWins);
            stat.setLoses(stat.getLoses() + deltaLoses);
            if (matchHighestStreak > stat.getHighestKillStreak()) {
                stat.setHighestKillStreak(matchHighestStreak);
            }
            stat.setScore(stat.getScore() + deltaScore);

            saveStatisticAsync(stat);

            if (Config.statistics_show_on_game_end) {
                Player online = Bukkit.getPlayer(uuid);
                if (online != null && online.isOnline()) {
                    double kdDiff = PlayerStatistic.round2(stat.getKD() - oldKD);
                    List<String> lines = formatGameOverLines(
                            stat, deltaTotalKills, deltaFinalKills, deltaDeaths,
                            kdDiff, deltaBeds, matchHighestStreak,
                            deltaWins, deltaLoses, deltaWins + deltaLoses, deltaScore
                    );
                    for (String line : lines) {
                        online.sendMessage(line);
                    }
                }
            }
        }
    }

    public List<String> formatGameOverLines(PlayerStatistic stat,
                                            int deltaTotalKills, int deltaFinalKills, int deltaDeaths,
                                            double kdDiff, int deltaBeds, int matchHighestStreak,
                                            int deltaWins, int deltaLoses, int deltaGames, int deltaScore) {
        List<String> out = new ArrayList<>();
        out.add(ColorUtil.color("&8&m----------------------------------------------------"));
        out.add(ColorUtil.color("&6&l战绩统计 &7- &f" + stat.getName()));
        out.add(statLine("总击杀", stat.getTotalKills(), deltaTotalKills));
        out.add(statLine("最终击杀", stat.getFinalKills(), deltaFinalKills));
        out.add(statLine("死亡数", stat.getDeaths(), deltaDeaths));
        out.add(statDoubleLine("K/D", stat.getKD(), kdDiff));
        out.add(statLine("破坏床数", stat.getDestroyedBeds(), deltaBeds));
        out.add(ColorUtil.color("&7最高连杀: &f" + stat.getHighestKillStreak()
                + (matchHighestStreak > 0 ? " &7(本局: &e" + matchHighestStreak + "&7)" : "")));
        out.add(statLine("胜场", stat.getWins(), deltaWins));
        out.add(statLine("败场", stat.getLoses(), deltaLoses));
        out.add(statLine("总场次", stat.getGames(), deltaGames));
        out.add(statLine("总积分", stat.getScore(), deltaScore));
        out.add(ColorUtil.color("&8&m----------------------------------------------------"));
        return out;
    }

    public List<String> formatProfileLines(PlayerStatistic stat) {
        List<String> out = new ArrayList<>();
        out.add(ColorUtil.color("&8&m----------------------------------------------------"));
        out.add(ColorUtil.color("&6&l战绩统计 &7- &f" + stat.getName()));
        out.add(ColorUtil.color("&7总击杀: &f" + stat.getTotalKills() + " &8(最终击杀: &e" + stat.getFinalKills() + "&8)"));
        out.add(ColorUtil.color("&7死亡数: &f" + stat.getDeaths()));
        out.add(ColorUtil.color("&7K/D: &f" + stat.getKD()));
        out.add(ColorUtil.color("&7破坏床数: &f" + stat.getDestroyedBeds()));
        out.add(ColorUtil.color("&7历史最高连杀: &e" + stat.getHighestKillStreak()));
        out.add(ColorUtil.color("&7胜场: &a" + stat.getWins() + " &8| &7败场: &c" + stat.getLoses()
                + " &8| &7总场次: &f" + stat.getGames() + " &8(&e" + stat.getWinRate() + "%&8)"));
        out.add(ColorUtil.color("&7总积分: &b" + stat.getScore()));
        out.add(ColorUtil.color("&8&m----------------------------------------------------"));
        return out;
    }

    private static String statLine(String label, int total, int delta) {
        if (delta != 0) {
            return ColorUtil.color("&7" + label + ": &f" + total + " &7(" + formatDiff(delta) + "&7)");
        }
        return ColorUtil.color("&7" + label + ": &f" + total);
    }

    private static String statDoubleLine(String label, double total, double delta) {
        if (Math.abs(delta) >= 0.005D) {
            return ColorUtil.color("&7" + label + ": &f" + total + " &7(" + formatDiff(delta) + "&7)");
        }
        return ColorUtil.color("&7" + label + ": &f" + total);
    }

    private static String formatDiff(int value) {
        if (value > 0) {
            return "&a+" + value;
        }
        if (value < 0) {
            return "&c" + value;
        }
        return "&70";
    }

    private static String formatDiff(double value) {
        if (value > 0) {
            return "&a+" + value;
        }
        if (value < 0) {
            return "&c" + value;
        }
        return "&70";
    }
}
