package cn.mcyyt.sbedwarsaddon.addon;

import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.BedwarsUtil;
import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.events.BedwarsGameStartedEvent;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * 1) 关闭实体碰撞箱: 服务端 setCollidable(false) + 客户端 Scoreboard Team COLLISION_RULE = NEVER
 * 2) 掉虚空直接死亡: 玩家在局内落到 void_instant_death_y 以下或受到虚空伤害时直接判定死亡，不再逐跳扣血
 */
public class NoCollisionAndVoidDeath implements Listener {

    private static final String NO_COLLISION_TEAM = "bwsba_nocoll";

    public static void applyNoCollision(Player player) {
        if (!Config.disable_collision || player == null || !player.isOnline()) {
            return;
        }
        try {
            player.setCollidable(false);
        } catch (Throwable ignored) {
        }
        try {
            Scoreboard sb = player.getScoreboard();
            if (sb == null && Bukkit.getScoreboardManager() != null) {
                sb = Bukkit.getScoreboardManager().getMainScoreboard();
            }
            if (sb != null) {
                Team existing = sb.getEntryTeam(player.getName());
                if (existing != null) {
                    existing.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
                } else {
                    Team team = sb.getTeam(NO_COLLISION_TEAM);
                    if (team == null) {
                        team = sb.registerNewTeam(NO_COLLISION_TEAM);
                    }
                    team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
                    if (!team.hasEntry(player.getName())) {
                        team.addEntry(player.getName());
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        applyNoCollision(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        applyNoCollision(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGameStarted(BedwarsGameStartedEvent event) {
        if (!Config.disable_collision || event.getGame() == null) {
            return;
        }
        for (Player player : event.getGame().getPlayers()) {
            applyNoCollision(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!Config.void_instant_death) {
            return;
        }
        if (event.getTo() == null || event.getTo().getY() > Config.void_instant_death_y) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null || player.isDead() || player.getHealth() <= 0.0D) {
            return;
        }
        if (player.getGameMode() == GameMode.SPECTATOR || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null || game.getState() != GameState.RUNNING || BedwarsUtil.isSpectator(game, player)) {
            return;
        }
        // 掉虚空直接死亡，保留 VOID 死因供 HurtTracker / 击杀播报正确归属击杀者
        player.setLastDamageCause(new EntityDamageEvent(player, EntityDamageEvent.DamageCause.VOID, 1000.0D));
        player.setHealth(0.0D);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVoidDamage(EntityDamageEvent event) {
        if (!Config.void_instant_death) {
            return;
        }
        if (event.getCause() != EntityDamageEvent.DamageCause.VOID || !(event.getEntity() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getEntity();
        if (player.isDead() || player.getHealth() <= 0.0D) {
            return;
        }
        if (player.getGameMode() == GameMode.SPECTATOR || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null || game.getState() != GameState.RUNNING || BedwarsUtil.isSpectator(game, player)) {
            return;
        }
        event.setDamage(Math.max(event.getDamage(), 1000.0D));
    }
}
