package cn.mcyyt.sbedwarsaddon;

import cn.mcyyt.sbedwarsaddon.addon.*;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.bridge.BedwarsBridge;
import cn.mcyyt.sbedwarsaddon.commands.CommandTabCompleter;
import cn.mcyyt.sbedwarsaddon.commands.Commands;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.config.LocaleConfig;
import cn.mcyyt.sbedwarsaddon.edit.EditGame;
import cn.mcyyt.sbedwarsaddon.listener.EventListener;
import cn.mcyyt.sbedwarsaddon.listener.GameListener;
import cn.mcyyt.sbedwarsaddon.listener.GameMessageListener;
import cn.mcyyt.sbedwarsaddon.listener.XPEventListener;
import cn.mcyyt.sbedwarsaddon.manager.ArenaManager;
import cn.mcyyt.sbedwarsaddon.manager.EditHolographicManager;
import cn.mcyyt.sbedwarsaddon.manager.HolographicManager;
import cn.mcyyt.sbedwarsaddon.menu.MenuManager;
import cn.mcyyt.sbedwarsaddon.statistics.StatisticsManager;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;

/**
 * SBedwarsAddon - BedwarsScoreBoardAddon ported to ScreamingBedwars.
 *
 * @author NanChi765
 */
public class Main extends JavaPlugin {

    @Getter
    private static Main instance;
    @Getter
    private ArenaManager arenaManager;
    @Getter
    private EditHolographicManager editHolographicManager;
    @Getter
    private HolographicManager holographicManager;
    @Getter
    private MenuManager menuManager;
    @Getter
    private LocaleConfig localeConfig;
    @Getter
    private StatisticsManager statisticsManager;

    @Override
    public FileConfiguration getConfig() {
        FileConfiguration config = Config.getConfig();
        return config == null ? super.getConfig() : config;
    }

    public void onEnable() {
        if (!getDescription().getName().equals("SBedwarsAddon") || !getDescription().getAuthors().contains("NanChi765")) {
            new Exception("Please don't edit plugin.yml!").printStackTrace();
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        instance = this;
        arenaManager = new ArenaManager();
        editHolographicManager = new EditHolographicManager();
        holographicManager = new HolographicManager();
        menuManager = new MenuManager();
        localeConfig = new LocaleConfig();
        statisticsManager = new StatisticsManager();
        Main.getInstance().getLocaleConfig().loadLocaleConfig();

        printMessage("§b  SBedwarsAddon §fv" + getDescription().getVersion() + " §7| §f作者: §aNanChi765 §7(原作者: Ram, YukiEnd)");
        printMessage("§7 ");
        printMessage("§b                  SBedwarsAddon");
        printMessage("§7 ");
        printMessage("§7 ");
        printMessage("§f  " + getLocaleConfig().getLanguage("version") + ": §a" + getDescription().getVersion());
        printMessage("§7 ");
        printMessage("§f  " + getLocaleConfig().getLanguage("author") + ": §aNanChi765");
        printMessage("§7 ");
        printMessage("§f  " + getLocaleConfig().getLanguage("website") + ": §emc.mcyyt.cn");
        printMessage("§7 ");
        printMessage("§b  SBedwarsAddon §fv" + getDescription().getVersion() + " §7| §f作者: §aNanChi765 §7(原作者: Ram, YukiEnd)");
        init();
    }

    public void onDisable() {
        if (instance == null) {
            return;
        }
        menuManager.getPlayers().forEach(player -> {
            if (player.isOnline()) {
                player.closeInventory();
            }
        });
        for (Arena arena : new ArrayList<>(arenaManager.getArenas().values())) {
            arena.onEnd();
        }
        if (statisticsManager != null) {
            statisticsManager.shutdown();
        }
        editHolographicManager.removeAll();
    }

    private void init() {
        boolean debug = getConfig().getBoolean("init_debug");
        String prefix = "[" + getDescription().getName() + "] ";
        printMessage(prefix + getLocaleConfig().getLanguage("loading"));
        boolean isDependent = true;
        Plugin bedWars = Bukkit.getPluginManager().getPlugin("BedWars");
        if (bedWars == null || !bedWars.isEnabled()) {
            printMessage(prefix + getLocaleConfig().getLanguage("no_bedwarsrel"));
            isDependent = false;
        }
        if (Bukkit.getPluginManager().getPlugin("ProtocolLib") == null) {
            printMessage(prefix + getLocaleConfig().getLanguage("no_protocollib"));
            isDependent = false;
        }
        if (!isDependent) {
            printMessage(prefix + getLocaleConfig().getLanguage("loading_failed"));
            Bukkit.getPluginManager().disablePlugin(instance);
            return;
        }
        // SBedwarsXP 存在时, 用本插件的监听器替换它自己的拾取监听器, 避免观战者获得经验.
        // 延迟一个 tick 执行, 这样即使 SBedwarsAddon 先加载, 也能抓到之后启用的 SBedwarsXP.
        Bukkit.getScheduler().runTask(this, () -> {
            if (!Bukkit.getPluginManager().isPluginEnabled("SBedwarsXP")) {
                return;
            }
            try {
                new ldcr.BedwarsXP.EventListeners();
                Plugin xpPlugin = Bukkit.getPluginManager().getPlugin("SBedwarsXP");
                for (RegisteredListener listener : HandlerList.getRegisteredListeners(xpPlugin)) {
                    if (listener.getListener() instanceof ldcr.BedwarsXP.EventListeners) {
                        HandlerList.unregisterAll(listener.getListener());
                    }
                }
                Bukkit.getPluginManager().registerEvents(new XPEventListener(), this);
                if (debug) {
                    printMessage(prefix + "SBedwarsXP hooked");
                }
            } catch (Throwable e) {
                printMessage(prefix + getLocaleConfig().getLanguage("bedwarsxp"));
                if (debug) {
                    e.printStackTrace();
                }
            }
        });
        try {
            Config.loadConfig();
        } catch (Exception e) {
            printMessage(prefix + getLocaleConfig().getLanguage("config_failed"));
            printMessage(prefix + e.toString());
            printMessage(prefix + getLocaleConfig().getLanguage("loading_failed"));
            Bukkit.getPluginManager().disablePlugin(instance);
            e.printStackTrace();
            return;
        }
        statisticsManager.initialize();
        try {
            printMessage(prefix + getLocaleConfig().getLanguage("register_listener"));
            this.registerEvents();
            printMessage(prefix + getLocaleConfig().getLanguage("listener_success"));
        } catch (Exception e) {
            printMessage(prefix + getLocaleConfig().getLanguage("listener_failed"));
            printMessage(prefix + e.toString());
            printMessage(prefix + getLocaleConfig().getLanguage("loading_failed"));
            Bukkit.getPluginManager().disablePlugin(instance);
            e.printStackTrace();
            return;
        }
        try {
            printMessage(prefix + getLocaleConfig().getLanguage("register_command"));
            Bukkit.getPluginCommand("bedwarsscoreboardaddon").setExecutor(new Commands());
            Bukkit.getPluginCommand("bedwarsscoreboardaddon").setTabCompleter(new CommandTabCompleter());
            // 注册短指令 /bwsba (别名 /sba /sbwaddon), 避免玩家必须输入 插件名:指令
            for (String commandName : new String[]{"bwsba"}) {
                org.bukkit.command.PluginCommand command = Bukkit.getPluginCommand(commandName);
                if (command != null) {
                    command.setExecutor(new Commands());
                    command.setTabCompleter(new CommandTabCompleter());
                }
            }
            printMessage(prefix + getLocaleConfig().getLanguage("command_success"));
        } catch (Exception e) {
            printMessage(prefix + getLocaleConfig().getLanguage("command_failed"));
            printMessage(prefix + getLocaleConfig().getLanguage("loading_failed"));
            Bukkit.getPluginManager().disablePlugin(instance);
            if (debug) {
                e.printStackTrace();
            }
            return;
        }
        printMessage(prefix + getLocaleConfig().getLanguage("load_success"));

        for (World world : Bukkit.getWorlds()) {
            world.setGameRuleValue("doDaylightCycle", "false");
            world.setGameRuleValue("doWeatherCycle", "false");
            world.setGameRuleValue("doFireTick", "false");
            world.setGameRuleValue("doMobSpawning", "false");
            if (Config.disable_advancements) {
                world.setGameRuleValue("announceAdvancements", "false");
            }
        }

        // 兜底：不管是正常倒计时开局、管理员用开局道具/指令强开，还是插件中途加载，
        // 只要游戏已经处于 RUNNING 状态，就保证 Arena、计分板、时间轴都被激活。
        Bukkit.getScheduler().runTaskTimer(this, this::ensureRunningArenas, 60L, 40L);
    }

    private void ensureRunningArenas() {
        try {
            String prefix = "[" + getDescription().getName() + "] ";
            for (org.screamingsandals.bedwars.api.game.Game apiGame
                    : org.screamingsandals.bedwars.api.BedwarsAPI.getInstance().getGames()) {
                if (apiGame.getStatus() != org.screamingsandals.bedwars.api.game.GameStatus.RUNNING) {
                    continue;
                }
                io.github.bedwarsrel.game.Game game = io.github.bedwarsrel.game.Game.of(apiGame);
                if (game == null) {
                    continue;
                }
                Arena arena = getArenaManager().getArena(game.getName());
                if (arena == null) {
                    arena = new Arena(game);
                    printMessage(prefix + "检测到游戏 " + game.getName() + " 已开始但计分板未初始化，已自动补启动");
                }
                if (arena.isOver()) {
                    continue;
                }
                arena.getTimeTask().prepareDisplay();
                if (!arena.getTimeTask().isRunning()) {
                    arena.startTimerCountdown();
                }
            }
        } catch (Throwable throwable) {
            if (getConfig().getBoolean("init_debug")) {
                throwable.printStackTrace();
            }
        }
    }

    private void printMessage(String str) {
        Bukkit.getConsoleSender().sendMessage(str);
    }

    private void registerEvents() {
        // BedwarsBridge 把 ScreamingBedwars 事件转换成插件使用的 BedwarsRel 风格事件。
        Bukkit.getPluginManager().registerEvents(new BedwarsBridge(), this);
        // EventListener 必须先于 FastRespawn 登记伤害。
        Bukkit.getPluginManager().registerEvents(new EventListener(), this);
        Bukkit.getPluginManager().registerEvents(new GameListener(), this);
        Bukkit.getPluginManager().registerEvents(new GameMessageListener(), this);
        Bukkit.getPluginManager().registerEvents(new LobbyScoreBoard(), this);
        Bukkit.getPluginManager().registerEvents(new SpawnNoBuild(), this);
        Bukkit.getPluginManager().registerEvents(new FastRespawn(), this);
        Bukkit.getPluginManager().registerEvents(new ChatFormat(), this);
        Bukkit.getPluginManager().registerEvents(new HidePlayer(), this);
        Bukkit.getPluginManager().registerEvents(new DeathItem(), this);
        Bukkit.getPluginManager().registerEvents(new Spectator(), this);
        Bukkit.getPluginManager().registerEvents(new GiveItem(), this);
        Bukkit.getPluginManager().registerEvents(new EditGame(), this);
        Bukkit.getPluginManager().registerEvents(new Compass(), this);
        Bukkit.getPluginManager().registerEvents(new Title(), this);
        Bukkit.getPluginManager().registerEvents(new KillSoulItem(), this);
        Bukkit.getPluginManager().registerEvents(new MotdManager(), this);
        Bukkit.getPluginManager().registerEvents(new DisableAdvancements(), this);
        Bukkit.getPluginManager().registerEvents(new BalanceTeams(), this);
        Bukkit.getPluginManager().registerEvents(new NoCollisionAndVoidDeath(), this);
    }
}
