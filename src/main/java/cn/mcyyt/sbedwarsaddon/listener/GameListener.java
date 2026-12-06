package cn.mcyyt.sbedwarsaddon.listener;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.events.*;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.addon.SelectTeam;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.ScoreboardUtil;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.scoreboard.Scoreboard;

import java.util.Map;
import java.util.UUID;

public class GameListener implements Listener {

    @EventHandler
    public void onStart(BedwarsGameStartEvent e) {
        if (e.isCancelled()) return;
        Game game = e.getGame();
        Map<UUID, Scoreboard> scoreboards = ScoreboardUtil.getScoreboards();
        for (Player player : game.getPlayers()) {
            if (scoreboards.containsKey(player.getUniqueId())) {
                ScoreboardUtil.removePlayer(player);
            }
        }
        // 兜底任务可能已经因为游戏进入 RUNNING 而提前建好 Arena，避免重复创建导致任务泄漏
        if (Main.getInstance().getArenaManager().getArena(game.getName()) == null) {
            new Arena(game);
        }
    }

    @EventHandler
    public void onStarted(BedwarsGameStartedEvent e) {
        Game game = e.getGame();
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            for (Player player : game.getPlayers()) {
                arena.getPlayerNameTeams().put(player.getName(), game.getPlayerTeam(player));
            }
            arena.getTimeTask().prepareDisplay();
            arena.startTimerCountdown();
        }
    }

    @EventHandler
    public void onOver(BedwarsGameOverEvent e) {
        Game game = e.getGame();
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onOver(e);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOverAccepted(BedwarsGameOverEvent e) {
        Arena arena = Main.getInstance().getArenaManager().getArena(e.getGame().getName());
        if (arena != null) {
            arena.setChatOver(true);
        }
    }

    @EventHandler
    public void onPlayerJoined(BedwarsPlayerJoinedEvent e) {
        Player player = e.getPlayer();
        Game game = e.getGame();
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onPlayerJoined(player);
        }
        if (game.getState() == GameState.WAITING) {
            for (Arena a : Main.getInstance().getArenaManager().getArenas().values()) {
                a.getRejoin().removePlayer(player.getName());
            }
        }
        Main.getInstance().getEditHolographicManager().remove(player);
    }

    @EventHandler
    public void onPlayerLeave(BedwarsPlayerLeaveEvent e) {
        Game game = e.getGame();
        Player player = e.getPlayer();
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onPlayerLeave(player);
        }
        if (player.isOnline()) {
            ProtocolManager m = ProtocolLibrary.getProtocolManager();
            try {
                PacketContainer packet = m.createPacket(PacketType.Play.Server.SCOREBOARD_OBJECTIVE);
                packet.getIntegers().write(0, 1);
                packet.getStrings().write(0, "bwsba-game-list");
                packet.getStrings().write(1, "bwsba-game-list");
                m.sendServerPacket(player, packet);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            try {
                PacketContainer packet = m.createPacket(PacketType.Play.Server.SCOREBOARD_OBJECTIVE);
                packet.getIntegers().write(0, 1);
                packet.getStrings().write(0, "bwsba-game-name");
                packet.getStrings().write(1, "bwsba-game-name");
                m.sendServerPacket(player, packet);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        Main.getInstance().getEditHolographicManager().remove(player);
        ScoreboardUtil.removePlayer(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEnd(BedwarsGameEndEvent e) {
        Game game = e.getGame();
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onEnd();
        }
        Main.getInstance().getArenaManager().removeArena(game.getName());
        for (Player player : game.getPlayers()) {
            if (player == null) continue;
            game.playerLeave(player, false);
        }
    }

    @EventHandler
    public void onResourceSpawnEvent(BedwarsResourceSpawnEvent event) {
        if (!Config.resource_no_drop_on_first_spawn) return;
        Arena arena = Main.getInstance().getArenaManager().getArena(event.getGame().getName());
        if (arena == null) return;
        String resourcePointKey = Utils.generateResourcePointKey(event);
        Map<String, Boolean> resourcePointFirstSpawn = arena.getResourceUpgrade().getResourcePointFirstSpawn();
        if (!resourcePointFirstSpawn.containsKey(resourcePointKey)) {
            event.setCancelled(true);
            resourcePointFirstSpawn.put(resourcePointKey, true);
        }
    }

    @EventHandler
    public void onTargetBlockDestroyed(BedwarsTargetBlockDestroyedEvent e) {
        Game game = e.getGame();
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena != null) {
            arena.onTargetBlockDestroyed(e);
        }
    }

    @EventHandler
    public void onPlayerKilled(BedwarsPlayerKilledEvent e) {
        Game game = e.getGame();
        if (game != null) {
            Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
            if (arena != null) {
                arena.onPlayerKilled(e);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onOpenTeamSelection(BedwarsOpenTeamSelectionEvent e) {
        if (!Config.select_team_enabled) {
            return;
        }
        e.setCancelled(true);
        SelectTeam.openSelectTeam(e.getGame(), (Player) e.getPlayer());
    }
}
