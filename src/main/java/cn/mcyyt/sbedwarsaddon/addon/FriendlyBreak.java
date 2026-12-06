package cn.mcyyt.sbedwarsaddon.addon;

import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.Team;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * 防止恶意挖掘队友脚下方块(含搭路边缘潜行/跳跃场景).
 *
 * 必须使用 EventPriority.HIGHEST:
 * ScreamingBedWars 0.2.42 在 HIGHEST 监听器里若开启 event-hacks.destroy 会把之前取消的 BlockBreakEvent
 * 重新 setCancelled(false); 本类在开局时动态注册 HIGHEST, 执行顺序在 ScreamingBedWars 之后, 确保拦截生效.
 */
public class FriendlyBreak implements Listener {

    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    @Getter
    private final HashMap<Player, Integer> friendlyBreakCount;
    private List<Listener> listeners;

    public FriendlyBreak(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        friendlyBreakCount = new HashMap<>();
        listeners = new ArrayList<>();
        listeners.add(this);
        Bukkit.getPluginManager().registerEvents(this, Main.getInstance());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFriendlyBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!arena.isAlivePlayer(player)) return;
        if (!Config.friendlybreak_kick_enabled) return;

        Team playerTeam = game.getPlayerTeam(player);
        if (playerTeam == null) return;

        Block broken = event.getBlock();
        if (broken == null) return;

        for (Player teamPlayer : playerTeam.getPlayers()) {
            if (teamPlayer == null || player.equals(teamPlayer) || !arena.isAlivePlayer(teamPlayer)) {
                continue;
            }

            if (!isStandingOnBlock(teamPlayer, broken)) {
                continue;
            }

            // 拦截破坏队友脚下方块
            event.setCancelled(true);

            friendlyBreakCount.put(player, friendlyBreakCount.getOrDefault(player, 0) + 1);
            int friendlyBreaks = friendlyBreakCount.getOrDefault(player, 0);
            int max_breaks = Config.friendlybreak_kick_max_breaks;

            player.sendMessage(ColorUtil.color(Config.friendlybreak_message_warning
                    .replace("{bwprefix}", Config.bwrelPrefix)
                    .replace("{breakcount}", String.valueOf(friendlyBreaks))
                    .replace("{max_breaks}", String.valueOf(max_breaks))));

            if (friendlyBreaks >= max_breaks) {
                friendlyBreakCount.remove(player);
                String kickMessage = ColorUtil.color(Config.friendlybreak_message_kick
                        .replace("{bwprefix}", Config.bwrelPrefix)
                        .replace("{breakcount}", String.valueOf(friendlyBreaks))
                        .replace("{max_breaks}", String.valueOf(max_breaks)));

                String broadCastMessage = ColorUtil.color(Config.friendlybreak_message_broadcast
                        .replace("{bwprefix}", Config.bwrelPrefix)
                        .replace("{breakcount}", String.valueOf(friendlyBreaks))
                        .replace("{max_breaks}", String.valueOf(max_breaks))
                        .replace("{playername}", player.getName())
                        .replace("{playerdisplayname}", player.getDisplayName())
                        .replace("{team}", playerTeam.getDisplayName())
                        .replace("{teamcolor}", playerTeam.getChatColor().toString()));
                for (Player gamePlayer : game.getPlayers()) {
                    gamePlayer.sendMessage(broadCastMessage);
                }

                sendToLobby(player, kickMessage);
            }
            break;
        }
    }

    /**
     * 判断队友是否站在该方块上(兼容搭路时潜行踩在方块边缘或轻跳的情况):
     * 1) 原版脚正下方方块匹配
     * 2) 玩家 0.6x0.6 碰撞箱四角在 y-0.1 与 y-1.0 高度落在目标方块上
     */
    private boolean isStandingOnBlock(Player teamPlayer, Block target) {
        Location loc = teamPlayer.getLocation();
        if (loc.getWorld() == null || !loc.getWorld().equals(target.getWorld())) {
            return false;
        }
        if (loc.getBlock().getRelative(BlockFace.DOWN).equals(target)) {
            return true;
        }
        int tx = target.getX();
        int ty = target.getY();
        int tz = target.getZ();
        double px = loc.getX();
        double py = loc.getY();
        double pz = loc.getZ();

        // 垂直方向: 方块顶面(ty + 1)在玩家脚底下方 0 ~ 1.25 格以内
        double footDelta = py - (ty + 1.0D);
        if (footDelta < -0.15D || footDelta > 1.25D) {
            return false;
        }
        // 水平方向: 玩家碰撞箱半径 0.3, 留 0.05 容差防止搭路边缘漏判
        double halfWidth = 0.35D;
        return px + halfWidth >= tx && px - halfWidth <= tx + 1.0D
                && pz + halfWidth >= tz && pz - halfWidth <= tz + 1.0D;
    }

    /**
     * 将玩家踢出本局并送回 ScreamingBedWars 配置的大厅(BC 模式下自动切回 bungee.server, 单服模式下传回游戏大厅).
     */
    private void sendToLobby(Player player, String kickMessage) {
        if (kickMessage != null && !kickMessage.isEmpty()) {
            player.sendMessage(kickMessage);
        }
        org.screamingsandals.bedwars.api.game.Game delegate = game.getDelegate();
        if (delegate != null) {
            try {
                delegate.leaveFromGame(player);
            } catch (Throwable ignored) {
            }
        }
        // BC 兜底: 若 5 tick 后玩家仍在当前子服且 BedWars 配置了 bungee.server, 通过 BungeeCord 通道送回大厅
        org.bukkit.plugin.Plugin bwPlugin = Bukkit.getPluginManager().getPlugin("BedWars");
        if (bwPlugin != null && bwPlugin.getConfig().getBoolean("bungee.enabled", false)) {
            final String lobbyServer = bwPlugin.getConfig().getString("bungee.server", "");
            if (lobbyServer != null && !lobbyServer.trim().isEmpty()) {
                final String targetServer = lobbyServer.trim();
                Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    try {
                        if (!Bukkit.getMessenger().isOutgoingChannelRegistered(Main.getInstance(), "BungeeCord")) {
                            Bukkit.getMessenger().registerOutgoingPluginChannel(Main.getInstance(), "BungeeCord");
                        }
                        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                        java.io.DataOutputStream out = new java.io.DataOutputStream(b);
                        out.writeUTF("Connect");
                        out.writeUTF(targetServer);
                        player.sendPluginMessage(Main.getInstance(), "BungeeCord", b.toByteArray());
                    } catch (Throwable ignored) {
                    }
                }, 5L);
            }
        }
    }

    public void onEnd() {
        if (listeners != null) {
            listeners.forEach(HandlerList::unregisterAll);
            listeners = null;
        }
    }
}
