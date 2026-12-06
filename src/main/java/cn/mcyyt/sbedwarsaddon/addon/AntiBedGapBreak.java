package cn.mcyyt.sbedwarsaddon.addon;

import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.events.PacketListener;
import com.comphenix.protocol.wrappers.BlockPosition;
import com.comphenix.protocol.wrappers.EnumWrappers;
import io.github.bedwarsrel.game.Game;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 完整迁移自 BedwarsScoreBoardAddon 的防隔缝隙(箱子/半砖等)挖床检测:
 *
 * - 在 ProtocolLib 的 BLOCK_DIG 封包层拦截, 先于 Bukkit BlockBreakEvent 与 ScreamingBedWars 判床
 * - 使用精确 3D 体素 DDA 射线遍历(不会跳过方块边角/0.0625 箱子缝隙), 且视线未命中床(firstHit == null)同样拦截
 * - START_DESTROY_BLOCK 仅静默拦截(防止秒破绕过且点床不刷提示); STOP_DESTROY_BLOCK 拦截 + 刷新方块 + 发送提示
 */
public class AntiBedGapBreak {

    private static final Set<Material> TRANSPARENT_MATERIALS;

    static {
        Set<Material> tempSet = new HashSet<>();
        tempSet.add(Material.AIR);
        tempSet.add(Material.WATER);
        tempSet.add(Material.STATIONARY_WATER);
        tempSet.add(Material.LAVA);
        tempSet.add(Material.STATIONARY_LAVA);
        tempSet.add(Material.CARPET);
        tempSet.add(Material.SNOW);

        TRANSPARENT_MATERIALS = Collections.unmodifiableSet(tempSet);
    }

    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    private PacketListener packetListener;

    public AntiBedGapBreak(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        registerPacketListener();
    }

    public void onEnd() {
        if (packetListener != null) {
            ProtocolLibrary.getProtocolManager().removePacketListener(packetListener);
            packetListener = null;
        }
    }

    private void registerPacketListener() {
        packetListener = new PacketAdapter(Main.getInstance(), ListenerPriority.HIGHEST, PacketType.Play.Client.BLOCK_DIG) {
            @Override
            public void onPacketReceiving(PacketEvent e) {
                if (e.isCancelled() || !Config.anti_gap_breakbed_enabled) {
                    return;
                }
                if (e.getPacketType() != PacketType.Play.Client.BLOCK_DIG) {
                    return;
                }

                Player player = e.getPlayer();
                if (player == null || !arena.isAlivePlayer(player)) {
                    return;
                }

                PacketContainer packet = e.getPacket();
                EnumWrappers.PlayerDigType digType = packet.getPlayerDigTypes().read(0);
                if (digType != EnumWrappers.PlayerDigType.STOP_DESTROY_BLOCK
                        && digType != EnumWrappers.PlayerDigType.START_DESTROY_BLOCK) {
                    return;
                }

                BlockPosition pos = packet.getBlockPositionModifier().read(0);
                World world = player.getWorld();
                if (world == null || !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
                    return;
                }

                Block brokenBlock = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
                if (brokenBlock.getType() != Material.BED_BLOCK) {
                    return;
                }

                int maxDistance = Math.max(1, Config.anti_gap_breakbed_distance);
                Block firstHit = traceFirstNonTransparentDDA(player, maxDistance);

                // 视线直接命中所挖的床方块, 或命中同一张床的另一半 -> 放行
                if (firstHit != null) {
                    if (firstHit.getX() == brokenBlock.getX()
                            && firstHit.getY() == brokenBlock.getY()
                            && firstHit.getZ() == brokenBlock.getZ()) {
                        return;
                    }
                    if (firstHit.getType() == Material.BED_BLOCK && isAdjacent(brokenBlock, firstHit)) {
                        return;
                    }
                }

                // 视线先打到箱子/遮挡方块, 或根本没对准床 -> 拦截封包
                e.setCancelled(true);

                // 仅在挖完(STOP_DESTROY_BLOCK)时刷新方块并发送提示; 点一下床(START)只静默拦截不刷屏
                if (digType == EnumWrappers.PlayerDigType.STOP_DESTROY_BLOCK) {
                    final int bx = pos.getX();
                    final int by = pos.getY();
                    final int bz = pos.getZ();
                    Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
                        if (!player.isOnline()) {
                            return;
                        }
                        if (world.isChunkLoaded(bx >> 4, bz >> 4)) {
                            world.getBlockAt(bx, by, bz).getState().update(true);
                        }
                        String msg = Config.anti_gap_breakbed_message;
                        if (msg != null && !msg.isEmpty()) {
                            player.sendMessage(ColorUtil.color(msg));
                        }
                    });
                }
            }
        };
        ProtocolLibrary.getProtocolManager().addPacketListener(packetListener);
    }

    /**
     * 精确 3D 体素 DDA (Amanatides & Woo) 射线遍历:
     * 逐面穿越每个 1x1x1 方块格, 绝不跳过任何箱子/方块边角.
     */
    private Block traceFirstNonTransparentDDA(Player player, int maxDistance) {
        Location eye = player.getEyeLocation();
        World world = eye.getWorld();
        if (world == null) {
            return null;
        }
        Vector dir = eye.getDirection();
        if (dir.lengthSquared() < 1.0E-8D) {
            return null;
        }
        dir.normalize();

        double ox = eye.getX();
        double oy = eye.getY();
        double oz = eye.getZ();
        double dx = dir.getX();
        double dy = dir.getY();
        double dz = dir.getZ();

        int x = (int) Math.floor(ox);
        int y = (int) Math.floor(oy);
        int z = (int) Math.floor(oz);

        int stepX = dx > 0 ? 1 : (dx < 0 ? -1 : 0);
        int stepY = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        int stepZ = dz > 0 ? 1 : (dz < 0 ? -1 : 0);

        double tDeltaX = stepX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dx);
        double tDeltaY = stepY == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dy);
        double tDeltaZ = stepZ == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dz);

        double tMaxX = stepX == 0 ? Double.POSITIVE_INFINITY
                : (stepX > 0 ? (x + 1.0D - ox) : (ox - x)) * tDeltaX;
        double tMaxY = stepY == 0 ? Double.POSITIVE_INFINITY
                : (stepY > 0 ? (y + 1.0D - oy) : (oy - y)) * tDeltaY;
        double tMaxZ = stepZ == 0 ? Double.POSITIVE_INFINITY
                : (stepZ > 0 ? (z + 1.0D - oz) : (oz - z)) * tDeltaZ;

        double maxT = maxDistance + 0.5D;
        double t = 0.0D;

        for (int iter = 0; iter < maxDistance * 4 + 16; iter++) {
            if (y >= 0 && y < 256 && world.isChunkLoaded(x >> 4, z >> 4)) {
                Block block = world.getBlockAt(x, y, z);
                if (!TRANSPARENT_MATERIALS.contains(block.getType())) {
                    return block;
                }
            }

            if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                t = tMaxX;
                x += stepX;
                tMaxX += tDeltaX;
            } else if (tMaxY <= tMaxZ) {
                t = tMaxY;
                y += stepY;
                tMaxY += tDeltaY;
            } else {
                t = tMaxZ;
                z += stepZ;
                tMaxZ += tDeltaZ;
            }

            if (t > maxT) {
                break;
            }
        }
        return null;
    }

    /**
     * 检查两个方块是否在六个方向上相邻
     */
    private boolean isAdjacent(Block b1, Block b2) {
        int dx = Math.abs(b1.getX() - b2.getX());
        int dy = Math.abs(b1.getY() - b2.getY());
        int dz = Math.abs(b1.getZ() - b2.getZ());
        return (dx + dy + dz) == 1;
    }
}
