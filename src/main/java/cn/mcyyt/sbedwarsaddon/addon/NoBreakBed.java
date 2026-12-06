package cn.mcyyt.sbedwarsaddon.addon;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.*;
import com.comphenix.protocol.wrappers.BlockPosition;
import com.comphenix.protocol.wrappers.EnumWrappers;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public class NoBreakBed {

    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    private volatile boolean bre;
    private PacketListener packetListener;

    public NoBreakBed(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        syncProtection();
    }

    void syncProtection() {
        if (!Config.nobreakbed_enabled || bre) {
            onEnd();
        } else if (packetListener == null) {
            registerPacketListener();
        }
    }

    void release() {
        bre = true;
        onEnd();

        for (Player player : game.getPlayers()) {
            if (!Config.nobreakbed_title.isEmpty() || !Config.nobreakbed_subtitle.isEmpty()) {
                Utils.sendTitle(player, 0.5, 2.5, 0.5, Config.nobreakbed_title, Config.nobreakbed_subtitle);
            }
            if (!Config.nobreakbed_message.isEmpty()) {
                player.sendMessage(Config.nobreakbed_message);
            }
        }
    }

    public String getTime() {
        return getTime(game.getTimeLeft());
    }

    String getTime(int timeLeft) {
        return !Config.nobreakbed_enabled || bre ? "0:00"
                : TimeTask.formatCountdown((long) timeLeft - Config.nobreakbed_gametime);
    }

    public void onEnd() {
        if (packetListener != null) {
            ProtocolLibrary.getProtocolManager().removePacketListener(packetListener);
            packetListener = null;
        }
    }

    private void registerPacketListener() {
        packetListener = new PacketAdapter(Main.getInstance(), ListenerPriority.HIGHEST, PacketType.Play.Client.BLOCK_DIG) {
            public void onPacketReceiving(PacketEvent e) {
                if (!Config.nobreakbed_enabled) {
                    return;
                }
                Player player = e.getPlayer();
                if (!arena.isAlivePlayer(player) || game.getState() != GameState.RUNNING) {
                    return;
                }
                if (!bre && e.getPacketType() == PacketType.Play.Client.BLOCK_DIG) {
                    PacketContainer packet = e.getPacket();
                    BlockPosition position = packet.getBlockPositionModifier().read(0);
                    Block block = new Location(player.getWorld(), position.getX(), position.getY(), position.getZ()).getBlock();
                    if (!block.getType().equals(game.getTargetMaterial())) {
                        return;
                    }
                    if (!packet.getPlayerDigTypes().read(0).equals(EnumWrappers.PlayerDigType.STOP_DESTROY_BLOCK)) {
                        return;
                    }
                    player.sendMessage(Config.nobreakbed_nobreakmessage);
                    e.setCancelled(true);
                    block.getState().update();
                }
            }
        };
        ProtocolLibrary.getProtocolManager().addPacketListener(packetListener);
    }
}
