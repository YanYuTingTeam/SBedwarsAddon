package cn.mcyyt.sbedwarsaddon.commands;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.game.Game;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.edit.EditGame;
import cn.mcyyt.sbedwarsaddon.statistics.PlayerStatistic;
import cn.mcyyt.sbedwarsaddon.statistics.StatisticsManager;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;

public class Commands implements CommandExecutor {

    // --------------- 权限常量 ---------------
    private static final String PERM_RELOAD = "bedwarsscoreboardaddon.reload";
    private static final String PERM_TASK = "bedwarsscoreboardaddon.task";
    private static final String PERM_TITLE = "bedwarsscoreboardaddon.title";
    private static final String PERM_MESSAGE = "bedwarsscoreboardaddon.message";
    private static final String PERM_EDIT = "bedwarsscoreboardaddon.edit";
    private static final String PERM_SHOP_SET = "bedwarsscoreboardaddon.shop.set";
    private static final String PERM_SHOP_LIST = "bedwarsscoreboardaddon.shop.list";
    private static final String PERM_SHOP_REMOVE = "bedwarsscoreboardaddon.shop.remove";

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("bedwarsscoreboardaddon") && !cmd.getName().equalsIgnoreCase("bwsba")) {
            return true;
        }

        if (args.length == 0) {
            sendPluginInfo(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "help":
                sendHelp(sender);
                break;
            case "reload":
                handleReload(sender);
                break;
            case "task":
                handleTask(sender, args);
                break;
            case "title":
                handleTitle(sender, args);
                break;
            case "message":
                handleMessage(sender, args);
                break;
            case "shop":
                handleShop(sender, args);
                break;
            case "edit":
                handleEdit(sender, args);
                break;
            case "stats":
                handleStats(sender, args);
                break;
            default:
                sendPrefixed(sender, Config.getLanguage("commands.message.help.unknown"));
                break;
        }
        return true;
    }

    // ======================== 子命令处理器 ========================

    private void sendPluginInfo(CommandSender sender) {
        String version = Main.getInstance().getDescription().getVersion();
        String verLabel = String.valueOf(Main.getInstance().getLocaleConfig().getLanguage("version"));
        String authorLabel = String.valueOf(Main.getInstance().getLocaleConfig().getLanguage("author"));

        sender.sendMessage("§f=====================================================");
        sender.sendMessage("");
        sender.sendMessage("§b               SBedwarsAddon");
        sender.sendMessage("");
        sender.sendMessage("§f  " + verLabel + ": §a" + version);
        sender.sendMessage("");
        sender.sendMessage("§f  " + authorLabel + ": §aNanChi765" + " §7(原作者: Ram, YukiEnd)");
        sender.sendMessage("");
        sender.sendMessage("§f=====================================================");
    }

    private void sendHelp(CommandSender sender) {
        String version = Main.getInstance().getDescription().getVersion();
        sender.sendMessage("§f=====================================================");
        sender.sendMessage("");
        sender.sendMessage("§b§l SBedwarsAddon §fv" + version + "  §7by §aNanChi765 §7(原作者: Ram, YukiEnd)");
        sender.sendMessage("");
        Config.getLanguageList("commands.help").forEach(sender::sendMessage);
        sender.sendMessage("");
        sender.sendMessage("§f=====================================================");
    }

    private void handleReload(CommandSender sender) {
        if (!checkPermission(sender, PERM_RELOAD)) return;

        Config.loadConfig();
        if (Main.getInstance().getStatisticsManager() != null) {
            Main.getInstance().getStatisticsManager().initialize();
        }

        Bukkit.getOnlinePlayers().stream()
                .filter(p -> Main.getInstance().getMenuManager().isOpen(p))
                .forEach(Player::closeInventory);

        for (Arena arena : new ArrayList<>(Main.getInstance().getArenaManager().getArenas().values())) {
            arena.getTimeTask().reload();
        }

        sendPrefixed(sender, Config.getLanguage("commands.message.reloaded"));
    }

    private void handleStats(CommandSender sender, String[] args) {
        if (!Config.statistics_enabled || Main.getInstance().getStatisticsManager() == null) {
            sender.sendMessage(ColorUtil.color("&c战绩统计功能未启用!"));
            return;
        }
        StatisticsManager manager = Main.getInstance().getStatisticsManager();
        if (args.length >= 2) {
            String targetName = args[1];
            Bukkit.getScheduler().runTaskAsynchronously(Main.getInstance(), () -> {
                PlayerStatistic stat = manager.findStatisticByName(targetName);
                Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
                    if (stat == null) {
                        sender.sendMessage(ColorUtil.color("&c找不到玩家 &f" + targetName + " &c的战绩数据!"));
                        return;
                    }
                    manager.formatProfileLines(stat).forEach(sender::sendMessage);
                });
            });
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(ColorUtil.color("&c控制台查询请指定玩家名: /bwsba stats <玩家名>"));
            return;
        }
        Player player = (Player) sender;
        Bukkit.getScheduler().runTaskAsynchronously(Main.getInstance(), () -> {
            PlayerStatistic stat = manager.getStatistic(player.getUniqueId(), player.getName());
            Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
                if (stat == null) {
                    player.sendMessage(ColorUtil.color("&c暂无战绩数据!"));
                    return;
                }
                manager.formatProfileLines(stat).forEach(player::sendMessage);
            });
        });
    }

    private void handleTask(CommandSender sender, String[] args) {
        if (!checkPermission(sender, PERM_TASK)) return;
        if (args.length < 3) return;

        Arena arena = Main.getInstance().getArenaManager().getArena(args[1]);
        if (arena == null) return;
        Game game = arena.getGame();
        if (game == null) return;

        switch (args[2].toLowerCase()) {
            case "day":
                game.setTime(1000);
                broadcastTitle(game, "", "§a§l时间恢复");
                break;
            case "night":
                game.setTime(18000);
                broadcastTitle(game, "", "§4§l午夜降临");
                break;
            case "randomevent":
                arena.getRandomEventsManager().switchNextEvent();
                break;
            case "respawntime":
                handleRespawn(sender, arena, args);
                break;
            case "teleport":
                handleTeleport(sender, arena, args);
                break;
        }
    }

    private void handleRespawn(CommandSender sender, Arena arena, String[] args) {
        if (args.length < 4) return;
        try {
            int time = Integer.parseInt(args[3]);
            arena.getRespawn().setRespawnTime(time);
        } catch (NumberFormatException e) {
            sender.sendMessage("请输入有效的数字: " + args[3]);
        }
    }

    private void handleTeleport(CommandSender sender, Arena arena, String[] args) {
        if (args.length < 4) return;
        switch (args[3].toLowerCase()) {
            case "start":
                arena.getTeleportTask().startTask();
                break;
            case "stop":
                arena.getTeleportTask().stopTask();
                break;
            default:
                sender.sendMessage("?");
                break;
        }
    }

    private void handleTitle(CommandSender sender, String[] args) {
        if (!checkPermission(sender, PERM_TITLE)) return;
        if (args.length < 3) return;

        Arena arena = Main.getInstance().getArenaManager().getArena(args[1]);
        if (arena == null) return;
        Game game = arena.getGame();
        if (game == null) return;

        String title = args[2].replace("\"\"", "");
        String subtitle = args.length >= 4 ? args[3].replace("\"\"", "") : "";

        if (!title.isEmpty() || !subtitle.isEmpty()) {
            broadcastTitle(game, title, subtitle);
        }
    }

    private void handleMessage(CommandSender sender, String[] args) {
        if (!checkPermission(sender, PERM_MESSAGE)) return;
        if (args.length < 3) return;

        Arena arena = Main.getInstance().getArenaManager().getArena(args[1]);
        if (arena == null) return;
        Game game = arena.getGame();
        if (game == null) return;

        String message = ColorUtil.color(args[2]);
        game.getPlayers().forEach(p -> p.sendMessage(message));
    }

    private void handleEdit(CommandSender sender, String[] args) {
        if (!requirePlayer(sender)) return;
        if (!checkPermission(sender, PERM_EDIT)) return;
        if (args.length < 2) {
            sendPrefixed(sender, Config.getLanguage("commands.message.help.edit_game"));
            return;
        }

        Game game = BedwarsRel.getInstance().getGameManager().getGame(args[1]);
        if (game == null) {
            sendPrefixed(sender, Config.getLanguage("commands.message.edit_game_error"));
        } else {
            EditGame.editGame((Player) sender, game);
        }
    }

    // ======================== Shop 命令 ========================

    private void handleShop(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sendShopHelp(sender);
            return;
        }

        if (!requirePlayer(sender)) return;
        Player player = (Player) sender;

        switch (args[1].toLowerCase()) {
            case "set":
                handleShopSet(player, args);
                break;
            case "list":
                handleShopList(player, args);
                break;
            case "remove":
                handleShopRemove(player, args);
                break;
            default:
                sendShopHelp(sender);
                break;
        }
    }

    private void handleShopSet(Player player, String[] args) {
        if (!checkPermission(player, PERM_SHOP_SET)) return;
        if (args.length < 4 || !args[2].equalsIgnoreCase("item")) {
            sendPrefixed(player, Config.getLanguage("commands.message.help.set_item_shop"));
            return;
        }

        Config.setShop(args[3], player.getLocation(), "item");
        sendPrefixed(player, Config.getLanguage("commands.message.set_item_shop"));
        Main.getInstance().getEditHolographicManager().displayGameLocation(player, args[3]);
    }

    private void handleShopList(Player player, String[] args) {
        if (!checkPermission(player, PERM_SHOP_LIST)) return;
        if (args.length < 3) {
            sendPrefixed(player, Config.getLanguage("commands.message.help.shop_list"));
            return;
        }

        String game = args[2];
        if (!Config.game_shop_item.containsKey(game)) {
            sendPrefixed(player, Config.getLanguage("commands.message.shop_list_error"));
            return;
        }

        sendShopList(player, game);
    }

    private void handleShopRemove(Player player, String[] args) {
        if (!checkPermission(player, PERM_SHOP_REMOVE)) return;
        if (args.length < 3) {
            sendPrefixed(player, Config.getLanguage("commands.message.help.remove_shop"));
            return;
        }

        String id = args[2];
        if (!Config.game_shop_shops.containsKey(id)) {
            sendPrefixed(player, Config.getLanguage("commands.message.failed_remove_shop"));
            return;
        }

        String shop = Config.game_shop_shops.get(id);
        Config.removeShop(shop);
        String game = shop.split("\\.")[0];
        Main.getInstance().getEditHolographicManager().displayGameLocation(player, game);

        sendPrefixed(player, Config.getLanguage("commands.message.remove_shop"));

        if (args.length > 3 && args[3].equalsIgnoreCase("true")) {
            sendShopList(player, game);
        }
    }

    private void sendShopHelp(CommandSender sender) {
        sender.sendMessage("");
        sendPrefixed(sender, Config.getLanguage("commands.message.help.shop_list"));
        sendPrefixed(sender, Config.getLanguage("commands.message.help.remove_shop"));
        sendPrefixed(sender, Config.getLanguage("commands.message.help.set_item_shop"));
    }

    // ======================== 工具方法 ========================

    private boolean checkPermission(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        sendPrefixed(sender, Config.getLanguage("commands.message.no_permission"));
        return false;
    }

    private boolean requirePlayer(CommandSender sender) {
        if (sender instanceof Player) {
            return true;
        }
        sendPrefixed(sender, Config.getLanguage("commands.message.not_player"));
        return false;
    }

    /**
     * 发送带前缀的消息
     * 参数使用 Object 以兼容 Config.getLanguage() 返回 Object 的情况
     */
    private void sendPrefixed(CommandSender sender, Object message) {
        String prefix = Config.getLanguage("commands.message.prefix");
        sender.sendMessage(prefix + message);
    }

    private void broadcastTitle(Game game, String title, String subtitle) {
        for (Player player : game.getPlayers()) {
            Utils.sendTitle(player, 0.0, 3.0, 0.5, title, subtitle);
        }
    }

    private void sendShopList(Player player, String game) {
        player.sendMessage("");
        player.sendMessage(Config.getLanguage("commands.message.shop_list"));
        player.sendMessage("");

        if (!Config.game_shop_item.containsKey(game)) {
            Main.getInstance().getEditHolographicManager().displayGameLocation(player, game);
            return;
        }

        String teleportBtn = Config.getLanguage("button.list_teleport");
        String teleportHover = Config.getLanguage("show_text.list_teleport");
        String removeBtn = Config.getLanguage("button.list_remove");
        String removeHover = Config.getLanguage("show_text.list_remove");

        for (String loc : Config.game_shop_item.get(game)) {
            Config.game_shop_shops.forEach((id, pl) -> {
                String expectedValue = game + ".shop.item - " + loc;
                if (!pl.equals(expectedValue)) return;

                String coloredLoc = loc.replace(",", "§f,§e");
                player.sendMessage("§f ID: §a" + id + " §f[§e" + coloredLoc + "§f]");

                String tpCommand = "/bwsbatp " + game + " " + loc;
                String rmCommand = "/bwsba shop remove " + id + " true";
                String playerName = player.getName();

                String json = String.format(
                        "{\"text\":\" \",\"extra\":" +
                                "[{\"text\":\"%s\",\"clickEvent\":{\"action\":\"run_command\",\"value\":\"%s\"}," +
                                "\"hoverEvent\":{\"action\":\"show_text\",\"value\":\"%s\"}}," +
                                "{\"text\":\"  \"}," +
                                "{\"text\":\"%s\",\"clickEvent\":{\"action\":\"run_command\",\"value\":\"%s\"}," +
                                "\"hoverEvent\":{\"action\":\"show_text\",\"value\":\"%s\"}}]}",
                        teleportBtn, tpCommand, teleportHover,
                        removeBtn, rmCommand, removeHover
                );

                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + playerName + " " + json);
                player.sendMessage("");
            });
        }

        Main.getInstance().getEditHolographicManager().displayGameLocation(player, game);
    }
}