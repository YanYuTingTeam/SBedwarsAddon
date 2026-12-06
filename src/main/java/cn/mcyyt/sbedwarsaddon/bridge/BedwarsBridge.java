package cn.mcyyt.sbedwarsaddon.bridge;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.events.BedwarsGameEndEvent;
import io.github.bedwarsrel.events.BedwarsGameOverEvent;
import io.github.bedwarsrel.events.BedwarsGameStartEvent;
import io.github.bedwarsrel.events.BedwarsGameStartedEvent;
import io.github.bedwarsrel.events.BedwarsOpenShopEvent;
import io.github.bedwarsrel.events.BedwarsOpenTeamSelectionEvent;
import io.github.bedwarsrel.events.BedwarsPlayerJoinedEvent;
import io.github.bedwarsrel.events.BedwarsPlayerJoinedTeamEvent;
import io.github.bedwarsrel.events.BedwarsPlayerKilledEvent;
import io.github.bedwarsrel.events.BedwarsPlayerLeaveEvent;
import io.github.bedwarsrel.events.BedwarsResourceSpawnEvent;
import io.github.bedwarsrel.events.BedwarsTargetBlockDestroyedEvent;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.Team;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.screamingsandals.bedwars.api.RunningTeam;

/**
 * Translates ScreamingBedwars events into the BedwarsRel style events the addon
 * was written against. Cancellation flags are forwarded where ScreamingBedwars
 * supports them.
 */
public class BedwarsBridge implements Listener {

    private Game game(org.screamingsandals.bedwars.api.game.Game game) {
        return BedwarsRel.getInstance().getGameManager().wrap(game);
    }

    private io.github.bedwarsrel.game.Team team(Game game, org.screamingsandals.bedwars.api.Team apiTeam) {
        if (game == null || apiTeam == null) {
            return null;
        }
        io.github.bedwarsrel.game.Team team = game.getTeam(apiTeam.getName());
        return team;
    }

    private void call(org.bukkit.event.Event event) {
        Bukkit.getPluginManager().callEvent(event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onGameStart(org.screamingsandals.bedwars.api.events.BedwarsGameStartEvent event) {
        Game game = game(event.getGame());
        logTeamColors(game);
        BedwarsGameStartEvent shim = new BedwarsGameStartEvent(game);
        call(shim);
        if (shim.isCancelled()) {
            event.setCancelled(true);
        }
    }

    /**
     * 把每支队伍的颜色打出来，方便排查“某个队伍颜色显示不对”的问题。
     */
    private void logTeamColors(Game game) {
        StringBuilder builder = new StringBuilder();
        for (Team team : game.getTeams().values()) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(team.getName())
                    .append("=")
                    .append(team.getColor().name())
                    .append('(')
                    .append(team.getChatColor())
                    .append(')');
        }
        Bukkit.getConsoleSender().sendMessage("[SBedwarsAddon] " + game.getName() + " 队伍颜色: " + builder);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onGameStarted(org.screamingsandals.bedwars.api.events.BedwarsGameStartedEvent event) {
        Game game = game(event.getGame());
        game.setTimeLeft(event.getGame().getGameTime());
        call(new BedwarsGameStartedEvent(game));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onGameEnding(org.screamingsandals.bedwars.api.events.BedwarsGameEndingEvent event) {
        Game game = game(event.getGame());
        RunningTeam winner = event.getWinningTeam();
        call(new BedwarsGameOverEvent(game, team(game, winner)));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onGameEnd(org.screamingsandals.bedwars.api.events.BedwarsGameEndEvent event) {
        Game game = game(event.getGame());
        call(new BedwarsGameEndEvent(game));
        BedwarsRel.getInstance().getGameManager().removeGame(game);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoined(org.screamingsandals.bedwars.api.events.BedwarsPlayerJoinedEvent event) {
        Game game = game(event.getGame());
        call(new BedwarsPlayerJoinedEvent(game, event.getPlayer(), team(game, event.getTeam())));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoinedTeam(org.screamingsandals.bedwars.api.events.BedwarsPlayerJoinTeamEvent event) {
        Game game = game(event.getGame());
        call(new BedwarsPlayerJoinedTeamEvent(game, event.getPlayer(),
                team(game, event.getPreviousTeam()), team(game, event.getTeam())));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerLeave(org.screamingsandals.bedwars.api.events.BedwarsPlayerLeaveEvent event) {
        Game game = game(event.getGame());
        call(new BedwarsPlayerLeaveEvent(game, event.getPlayer(), team(game, event.getTeam())));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerKilled(org.screamingsandals.bedwars.api.events.BedwarsPlayerKilledEvent event) {
        Game game = game(event.getGame());
        call(new BedwarsPlayerKilledEvent(game, event.getPlayer(), event.getKiller()));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onTargetBlockDestroyed(org.screamingsandals.bedwars.api.events.BedwarsTargetBlockDestroyedEvent event) {
        Game game = game(event.getGame());
        call(new BedwarsTargetBlockDestroyedEvent(game, event.getPlayer(), team(game, event.getTeam())));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onResourceSpawn(org.screamingsandals.bedwars.api.events.BedwarsResourceSpawnEvent event) {
        Game game = game(event.getGame());
        // 该地图由 SBedwarsAddon 接管资源生成(自定义间隔/上限/分摊/全息),
        // 直接取消 ScreamingBedwars 自带的生成器, 避免两边同时生成导致资源翻倍/爆炸。
        if (cn.mcyyt.sbedwarsaddon.Main.getInstance().getArenaManager().getArena(game.getName()) != null) {
            event.setCancelled(true);
            return;
        }
        BedwarsResourceSpawnEvent shim = new BedwarsResourceSpawnEvent(game, event.getLocation(), event.getResource());
        call(shim);
        if (shim.isCancelled()) {
            event.setCancelled(true);
            return;
        }
        if (shim.getResource() != null && !shim.getResource().equals(event.getResource())) {
            event.setResource(shim.getResource());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onOpenShop(org.screamingsandals.bedwars.api.events.BedwarsOpenShopEvent event) {
        Game game = game(event.getGame());
        BedwarsOpenShopEvent shim = new BedwarsOpenShopEvent(game, event.getPlayer(), event.getStore(), event.getEntity());
        call(shim);
        if (shim.isCancelled()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onOpenTeamSelection(org.screamingsandals.bedwars.api.events.BedwarsOpenTeamSelectionEvent event) {
        Game game = game(event.getGame());
        BedwarsOpenTeamSelectionEvent shim = new BedwarsOpenTeamSelectionEvent(game, event.getPlayer());
        call(shim);
        if (shim.isCancelled()) {
            event.setCancelled(true);
        }
    }
}
