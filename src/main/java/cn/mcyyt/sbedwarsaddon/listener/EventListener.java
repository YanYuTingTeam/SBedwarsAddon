package cn.mcyyt.sbedwarsaddon.listener;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.events.BedwarsPlayerJoinedTeamEvent;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import io.github.bedwarsrel.game.Team;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.addon.RandomEvents;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.edit.EditGame;
import cn.mcyyt.sbedwarsaddon.events.BedwarsTeamDeadEvent;
import cn.mcyyt.sbedwarsaddon.menu.MenuManager;
import cn.mcyyt.sbedwarsaddon.utils.BedwarsUtil;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Optional;

public class EventListener implements Listener {

    /**
     * 同步玩家在等待大厅物品栏第 2 格(slot 1)的队伍颜色羊毛.
     * 同时由 BedwarsPlayerJoinTeamEvent 与 LobbyScoreBoard 定时刷新调用, 保证首次选队和每次换队 100% 立即生效.
     */
    public static void syncLobbyTeamWool(Player player, Game game) {
        if (player == null || !player.isOnline() || game == null || game.getState() != GameState.WAITING) {
            return;
        }
        Team team = game.getPlayerTeam(player);
        if (team == null) {
            return;
        }
        short woolData = team.getColor().getDyeColor().getWoolData();
        String expectedName = team.getChatColor() + team.getName();

        ItemStack current = player.getInventory().getItem(1);
        if (current != null && current.getType() == Material.WOOL && current.getDurability() == woolData
                && current.hasItemMeta() && expectedName.equals(current.getItemMeta().getDisplayName())) {
            return;
        }
        // 如果第 2 格原来放的是 OP 的快速开局钻石, 把它顺手挪到第 5 格(slot 4)以免覆盖丢失
        if (current != null && current.getType() == Material.DIAMOND
                && (player.getInventory().getItem(4) == null || player.getInventory().getItem(4).getType() == Material.AIR)) {
            player.getInventory().setItem(4, current);
        }

        ItemStack wool = new ItemStack(Material.WOOL, 1, woolData);
        org.bukkit.inventory.meta.ItemMeta meta = wool.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(expectedName);
            wool.setItemMeta(meta);
        }
        player.getInventory().setItem(1, wool);
        player.updateInventory();
    }

    /**
     * 等待大厅选队伍后, 在物品栏第 2 格(slot 1)放入对应队伍颜色的羊毛方块.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLobbyTeamSelectWool(org.screamingsandals.bedwars.api.events.BedwarsPlayerJoinTeamEvent e) {
        org.screamingsandals.bedwars.api.game.Game apiGame = e.getGame();
        Player player = e.getPlayer();
        if (apiGame == null || player == null) {
            return;
        }
        Game game = BedwarsRel.getInstance().getGameManager().wrap(apiGame);
        Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> syncLobbyTeamWool(player, game), 2L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent e) {
        Player player = e.getPlayer();
        String message = e.getMessage();
        String[] args = message.split(" ");
        // 配置时 传送
        if (args[0].equalsIgnoreCase("/bwsbatp")) {
            e.setCancelled(true);
            if (args.length == 8 && player.hasPermission("bedwarsscoreboardaddon.teleport")) {
                String loc = message.substring(10 + args[1].length());
                Location location = Utils.toLocation(loc);
                if (location != null) {
                    player.teleport(location);
                    Main.getInstance().getEditHolographicManager().displayGameLocation(player, args[1]);
                }
            }
            return;
        }
        // 使用 ScreamingBedwars 自带创建地图命令(/bw add <地图>)时 打开创建地图配置菜单
        if (args[0].equalsIgnoreCase("/bw") || args[0].equalsIgnoreCase("/sbedwars:bw")
                || args[0].equalsIgnoreCase("/bedwarsrel:bw")) {
            String gameName = null;
            if (args.length > 2 && args[1].equalsIgnoreCase("add")) {
                gameName = args[2];
            } else if (args.length > 3 && args[1].equalsIgnoreCase("addgame")) {
                gameName = args[2];
            }
            if (gameName != null) {
                final String name = gameName;
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        Game game = BedwarsRel.getInstance().getGameManager().getGame(name);
                        if (game != null) {
                            EditGame.editGame(player, game);
                        }
                    }
                }.runTask(Main.getInstance());
            }
            return;
        }
        // rejoin相关
        if (!args[0].equalsIgnoreCase("/rejoin")) {
            return;
        }
        e.setCancelled(true);
        if (!Config.rejoin_enabled) {
            return;
        }
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game != null) {
            return;
        }
        for (Arena arena : Main.getInstance().getArenaManager().getArenas().values()) {
            if (arena.getRejoin().getPlayers().containsKey(player.getName())) {
                arena.getGame().playerJoins(player);
                return;
            }
        }
        player.sendMessage(Config.rejoin_message_error);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent e) {
        Player player = e.getEntity();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null) {
            return;
        }
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onDeath(player);
        }
        Team team = game.getPlayerTeam(player);
        if (team == null) {
            return;
        }
        int players = 0;
        for (Player p : team.getPlayers()) {
            if (!game.isSpectator(p)) {
                players++;
            }
        }
        if (game.getState() == GameState.RUNNING && players <= 1 && !game.isSpectator(player) && team.isDead(game)) {
            Bukkit.getPluginManager().callEvent(new BedwarsTeamDeadEvent(game, team));
            if (arena != null) {
                arena.getRejoin().removeTeam(team.getName());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent e) {
        Player player = e.getPlayer();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game != null) {
            Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
            if (arena != null) {
                arena.onRespawn(player);
            }
        }
        Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
            if (player.isOnline()) {
                Main.getInstance().getHolographicManager().getPlayerHolographic(player).forEach(holo -> holo.display(player));
            }
        }, 5L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.isCancelled()) {
            return;
        }
        Player player = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
            if (player.isOnline()) {
                Main.getInstance().getHolographicManager().getPlayerHolographic(player).forEach(holo -> holo.display(player));
            }
        }, 1L);
    }

    // https://github.com/BedwarsRel/BedwarsRel/blob/master/common/src/main/java/io/github/bedwarsrel/listener/PlayerListener.java#L492-L511
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onToggleFlight(PlayerToggleFlightEvent e) {
        Player player = e.getPlayer();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null || game.getState() != GameState.RUNNING || game.isSpectator(player) || !game.getPlayers().contains(player)) {
            return;
        }
        if (player.getGameMode() == GameMode.CREATIVE) e.setCancelled(false);
    }

    @EventHandler
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent e) {
        for (Arena arena : Main.getInstance().getArenaManager().getArenas().values()) {
            arena.onArmorStandManipulate(e);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onItemMerge(ItemMergeEvent e) {
        for (Arena arena : Main.getInstance().getArenaManager().getArenas().values()) {
            arena.onItemMerge(e);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onFoodLevelChange(FoodLevelChangeEvent e) {
        if (Config.hunger_change) {
            return;
        }
        if (!(e.getEntity() instanceof Player)) {
            return;
        }
        Player player = (Player) e.getEntity();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null) {
            return;
        }
        if (game.getState() != GameState.RUNNING) {
            return;
        }
        e.setFoodLevel(20);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onPlayerItemConsume(PlayerItemConsumeEvent e) {
        Player player = e.getPlayer();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null || game.getState() != GameState.RUNNING || BedwarsUtil.isSpectator(game, player)) {
            return;
        }
        Arena arena = Main.getInstance().getArenaManager().getArenas().get(game.getName());
        if (arena == null) {
            return;
        }
        if (!e.getItem().getType().equals(Material.POTION)) return;

        final int consumedSlot = player.getInventory().getHeldItemSlot();

        ItemStack itemStack = e.getItem().clone();
        PotionMeta potionMeta = (PotionMeta) itemStack.getItemMeta();
        if (potionMeta == null) return;

        // 物品冷却
        if (Config.do_not_drink_randomevent_same_effect && arena.getRandomEventsManager().hasActiveEvent()) {
            Optional<RandomEvents> currentEventOptional = arena.getRandomEventsManager().getCurrentEvent();
            if (currentEventOptional.isPresent()) {
                RandomEvents currentEvent = currentEventOptional.get();
                PotionEffectType eventEffectType = currentEvent.getEffectType();

                if (Utils.hasEffectOfType(potionMeta, itemStack, eventEffectType) && player.hasPotionEffect(eventEffectType)) {
                    e.setCancelled(true);
                    player.sendMessage("物品冷却中");
                    return;
                }
            }
        }

        // 清空药水瓶 (兼容堆叠药水喝完后空瓶落到其它格子的情况，同时清理副手并同步客户端)
        if (Config.clear_bottle) {
            Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
                if (!player.isOnline()) {
                    return;
                }
                player.getInventory().remove(Material.GLASS_BOTTLE);
                try {
                    ItemStack offHand = player.getInventory().getItemInOffHand();
                    if (offHand != null && offHand.getType() == Material.GLASS_BOTTLE) {
                        player.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
                    }
                } catch (Throwable ignored) {
                }
                player.updateInventory();
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null) return;
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onInteract(e);
        }
        if (e.isCancelled()) {
            return;
        }
        if (e.getItem() == null || !(e.getItem().getType() == Material.WATER_BUCKET || e.getItem().getType() == Material.LAVA_BUCKET) || e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (BedwarsUtil.isSpectator(game, player) || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        game.getRegion().addPlacedBlock(e.getClickedBlock().getRelative(e.getBlockFace()), null);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        Player player = e.getPlayer();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null) return;
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onInteractEntity(e);
        }
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent e) {
        Main.getInstance().getEditHolographicManager().remove(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Main.getInstance().getEditHolographicManager().remove(e.getPlayer());
        Player player = e.getPlayer();
        MenuManager man = Main.getInstance().getMenuManager();
        man.removePlayer(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrackedDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer((Player) e.getEntity());
        if (game == null) return;
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null && arena.getGame() == game) arena.getHurtTracker().onDamage(e);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        Player player = (Player) e.getEntity();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null) return;
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onDamage(e);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamageEntity(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player) || !(e.getDamager() instanceof Player)) return;
        Player player = (Player) e.getEntity();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null) return;
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onEntityDamageByEntity(e);
        }
    }

    @EventHandler
    public void onPearlDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getDamager() instanceof EnderPearl)) return;
        Player player = (Player) event.getEntity();
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null || game.getState() != GameState.RUNNING) return;
        if (Config.pearlnodamage_autodetect) {
            if (!BedwarsUtil.isXpMode(game)) event.setCancelled(true);
        } else if (Config.pearlnodamage_enabled) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onHangingBreak(HangingBreakEvent e) {
        Main.getInstance().getArenaManager().getArenas().values().forEach(arena -> {
            arena.onHangingBreak(e);
        });
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        Player player = (Player) e.getPlayer();
        MenuManager man = Main.getInstance().getMenuManager();
        man.removePlayer(player);
    }

}
