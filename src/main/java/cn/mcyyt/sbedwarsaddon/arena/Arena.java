package cn.mcyyt.sbedwarsaddon.arena;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.events.BedwarsGameOverEvent;
import io.github.bedwarsrel.events.BedwarsPlayerKilledEvent;
import io.github.bedwarsrel.events.BedwarsTargetBlockDestroyedEvent;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import io.github.bedwarsrel.game.Team;
import lombok.Getter;
import lombok.Setter;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.addon.*;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.storage.PlayerGameStorage;
import cn.mcyyt.sbedwarsaddon.utils.BedwarsUtil;
import cn.mcyyt.sbedwarsaddon.utils.PlaceholderAPIUtil;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class Arena {

    @Getter
    private final Game game;
    @Getter
    private final TimeTask timeTask;
    @Getter
    private volatile boolean isOver;
    @Getter
    @Setter
    private volatile boolean chatOver;
    //
    @Getter
    private PlayerGameStorage playerGameStorage;
    @Getter
    private final HurtTracker hurtTracker;
    @Getter
    private DeathMode deathMode;
    @Getter
    private HealthBar healthBar;
    @Getter
    private NoBreakBed noBreakBed;
    @Getter
    private ResourceUpgrade resourceUpgrade;
    @Getter
    private Holographic holographic;
    @Getter
    private Graffiti graffiti;
    @Getter
    private RandomEvents randomEventsManager;
    @Getter
    private WitherBow witherBow;
    @Getter
    private Respawn respawn;
    @Getter
    private HealthLevel healthLevel;
    @Getter
    private ArrayList<UUID> invisiblePlayers;
    //
    @Getter
    private Actionbar actionbar;
    @Getter
    private ScoreBoard scoreBoard;
    // 缝隙拆床
    @Getter
    private AntiBedGapBreak antiBedGapBreak;
    @Getter
    private LobbyBlock lobbyBlock;
    @Getter
    private GameChest gameChest;
    @Getter
    private GenSplit genSplit;
    @Getter
    private Rejoin rejoin;
    @Getter
    private final ArenaTasks tasks = new ArenaTasks();
    private ArenaTask gameClock;
    @Getter
    private Shop shop;
    // 用于获取最终结算时 排列玩家击杀数 标题"最终击杀"的队伍颜色...
    @Getter
    private Map<String, Team> playerNameTeams = new HashMap<>();
    // 记录本局参与玩家的 UUID, 方便局末战绩持久化统计
    @Getter
    private Map<String, UUID> playerNameUuids = new HashMap<>();
    // 恶意破坏方块
    @Getter
    private FriendlyBreak friendlyBreak;
    // 随机传送
    @Getter
    private TeleportTask teleportTask;

    public Arena(Game game) {
        Main.getInstance().getArenaManager().addArena(game.getName(), this);
        this.game = game;
        this.isOver = false;
        World gameWorld = game.getRegion().getWorld();
        gameWorld.setGameRuleValue("doDaylightCycle", "false");
        gameWorld.setGameRuleValue("doWeatherCycle", "false");
        gameWorld.setGameRuleValue("doFireTick", "false");
        gameWorld.setGameRuleValue("doMobSpawning", "false");

        // 需要刷新的游戏资讯类 优先级较高
        playerGameStorage = new PlayerGameStorage(this);
        deathMode = new DeathMode(this);
        healthBar = new HealthBar(this);
        noBreakBed = new NoBreakBed(this);
        resourceUpgrade = new ResourceUpgrade(this);
        holographic = new Holographic(this, resourceUpgrade);
        graffiti = new Graffiti(this);
        randomEventsManager = new RandomEvents(this);
        witherBow = new WitherBow(this);
        respawn = new Respawn(this);
        healthLevel = new HealthLevel(this);
        invisiblePlayers = new ArrayList<>();

        // 游戏资讯刷新 务必将其放在靠后位置 否则容易空指针
        actionbar = new Actionbar(this);
        scoreBoard = new ScoreBoard(this);
        timeTask = new TimeTask(this);
        //
        antiBedGapBreak = new AntiBedGapBreak(this);
        lobbyBlock = new LobbyBlock(this);
        gameChest = new GameChest(this);
        genSplit = new GenSplit(this);
        rejoin = new Rejoin(this);
        shop = new Shop(this);
        friendlyBreak = new FriendlyBreak(this);
        teleportTask = new TeleportTask(this);
        hurtTracker = new HurtTracker(this);

        // 记录开局时所有参与玩家的队伍和 UUID
        for (Player p : game.getPlayers()) {
            if (p != null) {
                playerNameUuids.put(p.getName(), p.getUniqueId());
                Team team = game.getPlayerTeam(p);
                if (team != null) {
                    playerNameTeams.put(p.getName(), team);
                }
            }
        }
    }

    public void startTimerCountdown() {
        if (gameClock != null || tasks.isClosed() || isOver || game.getState() != GameState.RUNNING) return;

        game.getRunningTasks().forEach(BukkitTask::cancel);
        game.getRunningTasks().clear();

        gameClock = tasks.repeat(task -> {
            if (game.getTimeLeft() == 0) {
                stopGameClock();
                game.setOver(true);
                game.getCycle().checkGameOver();
                return;
            }
            if (game.getState() == GameState.STOPPED || game.getPlayers().isEmpty()) {
                stopGameClock();
                onOver(new BedwarsGameOverEvent(game, null));
                onEnd();
                return;
            }
            game.setTimeLeft(game.getTimeLeft() - 1);
            if (!isOver()) actionbar.sendActionbar();
        }, 20L, 20L);
        game.addRunningTask(gameClock.getBukkitTask());
        timeTask.start();
        if (timeTask.isRunning()) actionbar.sendActionbar();
    }

    private void stopGameClock() {
        if (gameClock == null) return;
        gameClock.cancel();
        game.removeRunningTask(gameClock.getBukkitTask());
        gameClock = null;
    }

    public void onTargetBlockDestroyed(BedwarsTargetBlockDestroyedEvent e) {
        Player player = e.getPlayer();
        Game eGame = e.getGame();
        // 绝杀模式里由插件自己拆床(没有玩家上下文), 这时 player 为 null, 不能直接拿它取名
        if (player == null) {
            holographic.onTargetBlockDestroyed(e);
            scoreBoard.updateScoreboard();
            return;
        }
        if (!isAlivePlayer(eGame, player)) {
            return;
        }
        playerGameStorage.addBeds(player.getName(), 1);
        holographic.onTargetBlockDestroyed(e);
        scoreBoard.updateScoreboard();
    }

    public void onDeath(Player player) {
        invisiblePlayers.remove(player.getUniqueId());
        playerGameStorage.onDie(player);
        PlaySound.playSound(player, Config.play_sound_sound_death);
        scoreBoard.updateScoreboard();
    }

    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player && isAlivePlayer((Player) e.getEntity())) {
            // 掉虚空直接判死, 不要一刀一刀扣血(原版 BedwarsRel 是 die-on-void: true 的行为)
            if (e.getCause() == EntityDamageEvent.DamageCause.VOID) {
                e.setDamage(1000.0D);
                return;
            }
            respawn.onDamage(e);
        }
    }

    public void onEntityDamageByEntity(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player) || !(e.getDamager() instanceof Player)) return;
        Player player = (Player) e.getEntity();
        Player damager = (Player) e.getDamager();
        if (isAlivePlayer(player) && isAlivePlayer(damager) && respawn.onPlayerAttack(player, damager)) {
            e.setCancelled(true);
        }
    }

    public void onInteractEntity(PlayerInteractEntityEvent e) {
        // 商店 NPC 由本插件生成, 不在 ScreamingBedwars 的商店注册表里,
        // 所以右键时由我们自己打开该地图的默认商店 (shop.enabled_addonopen)
        if (shop != null && Config.shop_enabled && Config.shop_enabled_addonopen
                && shop.isShop(e.getRightClicked())) {
            e.setCancelled(true);
            openShop(e.getPlayer());
            return;
        }
        if (isAlivePlayer(e.getPlayer())) {
            graffiti.onInteractEntity(e);
        }
    }

    private void openShop(Player player) {
        if (!isAlivePlayer(player)) {
            return;
        }
        // 优先交给 SBedwarsShop (BedWars1058 风格商店), 未安装时退回 ScreamingBedwars 默认商店
        if (Bukkit.getPluginManager().isPluginEnabled("SBedwarsShop")) {
            try {
                Class<?> api = Class.forName("cn.mcyyt.sbedwarsshop.ShopAPI");
                Object opened = api.getMethod("open", Player.class).invoke(null, player);
                if (opened instanceof Boolean && (Boolean) opened) {
                    return;
                }
            } catch (Throwable ignored) {
                // 反射失败, 继续走默认商店
            }
        }
        try {
            org.screamingsandals.bedwars.api.BedwarsAPI.getInstance().openDefaultStore(player);
        } catch (Throwable t) {
            Bukkit.getLogger().warning("[SBedwarsAddon] 打开商店失败: " + t);
        }
    }

    public void onInteract(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        if (!isGamePlayer(game, player)) return;
        // 如果重生者可以打开 同时不是旁观者
        // 否则 判断是否正在重生/是旁观者
        if (Config.game_chest_auto_create_team_chest_respawning_open && !game.isSpectator(player)) {
            gameChest.onInteract(e);
        } else if (isAlivePlayer(game, player)) {
            gameChest.onInteract(e);
        }
    }

    public void onHangingBreak(HangingBreakEvent e) {
        graffiti.onHangingBreak(e);
    }

    public void onRespawn(Player player) {
        respawn.onRespawn(player, false);
    }

    public void onPlayerKilled(BedwarsPlayerKilledEvent e) {
        Player player = e.getPlayer();
        HurtTracker.KillInfo kill = hurtTracker.getKill(e);
        Player killer = kill.getKiller();
        Game eGame = e.getGame();
        if (!isGamePlayer(eGame, player) || game.getPlayerTeam(player) == null) {
            return;
        }
        if (kill.isCountKill() && isGamePlayer(eGame, killer)) {
            playerGameStorage.onKill(player, killer, game.getPlayerTeam(player).isDead(game));
            PlaySound.playSound(killer, Config.play_sound_sound_kill);
        } else if (!Config.isBedwarsXPEnabled) {
            playerGameStorage.resetKillStreak(player.getName());
        }

        scoreBoard.updateScoreboard();
    }

    public void onOver(BedwarsGameOverEvent e) {
        if (isOver) return;
        isOver = true;
        teleportTask.stopTask();
        timeTask.stop();
        // 恢复边界
        deathMode.onOver();
        if (game.getState() != GameState.RUNNING || e.getGame().getPlayers().isEmpty()) return;
        // 战绩结算
        if (Config.overstats_enabled && e.getWinner() != null) {
            Team winner = e.getWinner();

            // 计算击杀数排名
            Map<String, Integer> totalkills = playerGameStorage.getTotalkills();
            List<Map.Entry<String, Integer>> sortedKills = new ArrayList<>(totalkills.entrySet());
            sortedKills.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
            List<String> player_kill_rank_name = new ArrayList<>();
            List<Integer> player_kill_rank_kills = new ArrayList<>();
            for (int i = 0; i < Math.min(3, sortedKills.size()); i++) {
                player_kill_rank_name.add(sortedKills.get(i).getKey());
                player_kill_rank_kills.add(sortedKills.get(i).getValue());
            }
            for (int i = player_kill_rank_name.size(); i < 3; i++) {
                player_kill_rank_name.add("无");
                player_kill_rank_kills.add(0);
            }

            // 计算KDA
            Set<String> allPlayers = new HashSet<>(totalkills.keySet());
            allPlayers.addAll(playerGameStorage.getBeds().keySet());
            List<Map.Entry<String, Double>> sortedKdas = new ArrayList<>();
            for (String playerName : allPlayers) {
                sortedKdas.add(new AbstractMap.SimpleEntry<>(playerName, calculateSpecialKda(playerName)));
            }
            sortedKdas.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

            List<String> player_kda_rank_name = new ArrayList<>();
            List<Double> player_kda_rank_kda = new ArrayList<>();
            for (int i = 0; i < Math.min(3, sortedKdas.size()); i++) {
                player_kda_rank_name.add(sortedKdas.get(i).getKey());
                player_kda_rank_kda.add(sortedKdas.get(i).getValue());
            }
            for (int i = player_kda_rank_name.size(); i < 3; i++) {
                player_kda_rank_name.add("无");
                player_kda_rank_kda.add(0.0);
            }

            StringBuilder win_team_player_list = new StringBuilder();
            for (Player player : winner.getPlayers()) {
                win_team_player_list.append(((win_team_player_list.length() > 0) ? ", " + player.getName() : player.getName()).toCharArray());
            }

            if (Config.overstats_title_enabled) {
                // 结算 Title
                long baseDelay = 120L;
                long delayBetween = 80L;

                // 第一阶段
                tasks.later(() -> game.getPlayers().forEach(player ->
                        Utils.sendTitle(player, 1.0, 2.0, 1.0, "&e游戏结束", "&e正在统计本局比赛..")), baseDelay);

                // 第二阶段
                tasks.later(() -> {
                    if (game.getState() == GameState.STOPPED || playerGameStorage == null) return;
                    game.getPlayers().forEach(player ->
                            Utils.sendTitle(player, 1.0, 2.0, 1.0,
                                    "&c最高连杀： " + playerGameStorage.getHighestKillStreak(player.getName()),
                                    "&eKDA： &c" + calculateSpecialKda(player.getName())));
                }, baseDelay + delayBetween);

                // 第三阶段
                tasks.later(() -> {
                    if (game.getState() == GameState.STOPPED || playerGameStorage == null) return;
                    String firstKdaPlayerName = player_kda_rank_name.get(0);

                    ChatColor firstKdaPlayerTeamColor = ChatColor.WHITE;
                    Team firstKdaPlayerTeam = playerNameTeams.get(firstKdaPlayerName);
                    if (firstKdaPlayerTeam != null) {
                        firstKdaPlayerTeamColor = firstKdaPlayerTeam.getChatColor();
                    }

                    final ChatColor finalColor = firstKdaPlayerTeamColor;
                    game.getPlayers().forEach(player ->
                            Utils.sendTitle(player, 1.0, 2.0, 1.0,
                                    finalColor + firstKdaPlayerName,
                                    "&d&l全&e&l场&c&l最&b&l佳"));
                }, baseDelay + 2 * delayBetween);
            }

            if (!Config.overstats_message.isEmpty()) {
                for (Player player : game.getPlayers()) {
                    for (String msg : Config.overstats_message) {
                        msg = PlaceholderAPIUtil.setPlaceholders(player, msg);
                        player.sendMessage(msg.replace("{color}", winner.getChatColor() + "")
                                .replace("{win_team}", winner.getName())
                                .replace("{win_team_players}", win_team_player_list.toString())
                                .replace("{first_1_kills_player}", player_kill_rank_name.get(0))
                                .replace("{first_2_kills_player}", player_kill_rank_name.get(1))
                                .replace("{first_3_kills_player}", player_kill_rank_name.get(2))
                                .replace("{first_1_kills}", player_kill_rank_kills.get(0) + "")
                                .replace("{first_2_kills}", player_kill_rank_kills.get(1) + "")
                                .replace("{first_3_kills}", player_kill_rank_kills.get(2) + "")
                                .replace("{first_1_kda_player}", player_kda_rank_name.get(0))
                                .replace("{first_2_kda_player}", player_kda_rank_name.get(1))
                                .replace("{first_3_kda_player}", player_kda_rank_name.get(2))
                                .replace("{first_1_kda}", String.format("%.2f", player_kda_rank_kda.get(0)))
                                .replace("{first_2_kda}", String.format("%.2f", player_kda_rank_kda.get(1)))
                                .replace("{first_3_kda}", String.format("%.2f", player_kda_rank_kda.get(2))));
                    }
                }
            }
        }
        // 持久化统计结算与 BedwarsRel 风格局末统计面板
        if (Main.getInstance().getStatisticsManager() != null) {
            Main.getInstance().getStatisticsManager().recordGameOver(this, e.getWinner());
        }
    }

    public void onEnd() {
        if (!tasks.close()) return;
        stopGameClock();
        hurtTracker.onEnd();
        teleportTask.stopTask();
        timeTask.stop();
        if (!isOver && deathMode.isEnabledDeathMode()) deathMode.onOver();

        playerGameStorage = null;
        deathMode = null;
        healthBar.onEnd();
        healthBar = null;
        noBreakBed.onEnd();
        noBreakBed = null;
        resourceUpgrade = null;
        holographic.remove();
        holographic = null;
        graffiti.reset();
        graffiti = null;
        randomEventsManager = null;
        witherBow.onEnd();
        witherBow = null;
        respawn = null;
        healthLevel = null;
        invisiblePlayers.clear();
        invisiblePlayers = null;

        actionbar = null;
        scoreBoard = null;

        antiBedGapBreak.onEnd();
        antiBedGapBreak = null;
        lobbyBlock = null;
        gameChest.clearChest();
        gameChest = null;
        genSplit.onEnd();
        genSplit = null;
        rejoin = null;
        shop.remove();
        shop = null;
        playerNameTeams = null;
        friendlyBreak.onEnd();
        friendlyBreak = null;
        teleportTask = null;

        Main.getInstance().getArenaManager().removeArena(game.getName());
    }

    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent e) {
        holographic.onArmorStandManipulate(e);
    }

    public void onItemMerge(ItemMergeEvent e) {
        if (!Config.item_merge && game.getRegion().isInRegion(e.getEntity().getLocation())) {
            e.setCancelled(true);
        }
    }

    public void onPlayerLeave(Player player) {
        holographic.onPlayerLeave(player);
        if (Config.rejoin_enabled) {
            if (game.getState() == GameState.RUNNING && !game.isSpectator(player)) {
                Team team = game.getPlayerTeam(player);
                if (team != null) {
                    if (team.getPlayers().size() > 1 && !team.isDead(game)) {
                        rejoin.addPlayer(player);
                        return;
                    }
                }
            }
            rejoin.removePlayer(player.getName());
        }
        gameChest.onPlayerLeave(player);
        respawn.onPlayerLeave(player);
    }

    public void onPlayerJoined(Player player) {
        if (Config.rejoin_enabled) {
            rejoin.rejoin(player);
        }
        respawn.onPlayerJoined(player);
        holographic.onPlayerJoin(player);
        graffiti.onPlayerJoin(player);
        shop.onPlayerJoined(player);
    }

    public Boolean isGame(Game game) {
        return game != null && game.getName().equals(this.game.getName());
    }

    public Boolean isGamePlayer(Player player) {
        return isGamePlayer(BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player), player);
    }

    public Boolean isAlivePlayer(Player player) {
        return isGame(BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player)) && !BedwarsUtil.isSpectator(this.game, player);
    }

    public Boolean isGamePlayer(Game game, Player player) {
        return isGame(game) && this.game.getPlayers().contains(player);
    }

    public Boolean isAlivePlayer(Game game, Player player) {
        return isGame(game) && !BedwarsUtil.isSpectator(this.game, player);
    }


    public double calculateSpecialKda(String playerName) {
        int kills = playerGameStorage.getKills(playerName);
        int deaths = playerGameStorage.getDies(playerName);
        int bedsDestroyed = playerGameStorage.getBeds(playerName);
        int totalScore = kills + (bedsDestroyed * 5);

        if (!Config.overstats_title_fix_kda) {
            return totalScore;
        }

        if (deaths == 0) {
            return totalScore;
        } else {
            double rawKda = (double) totalScore / deaths;
            return Math.round(rawKda * 100.0) / 100.0;
        }
    }
}
