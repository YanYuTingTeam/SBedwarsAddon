package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.events.BedwarsPlayerJoinedEvent;
import io.github.bedwarsrel.events.BedwarsPlayerKilledEvent;
import io.github.bedwarsrel.events.BedwarsPlayerLeaveEvent;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.events.BoardAddonPlayerRespawnEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public class HurtTracker implements Listener {

    private static final KillInfo EMPTY = new KillInfo(null, true, false);
    private final Arena arena;
    private final Game game;
    private final Map<UUID, HurtInfo> hurts = new HashMap<>();
    private final Map<BedwarsPlayerKilledEvent, KillInfo> kills = new IdentityHashMap<>();
    private final Map<EntityDamageEvent, UUID> damagers = new WeakHashMap<>();

    public HurtTracker(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        Bukkit.getPluginManager().registerEvents(this, Main.getInstance());
    }

    public void setDamager(EntityDamageEvent e, Player player) {
        if (e != null && player != null) damagers.put(e, player.getUniqueId());
    }

    public void onDamage(EntityDamageEvent e) {
        UUID damagerId = damagers.remove(e);
        if (e.isCancelled() || !(e.getEntity() instanceof Player)
                || e.getCause() == DamageCause.VOID || e.getDamage() <= 0) {
            return;
        }
        Player player = (Player) e.getEntity();
        if (game.getState() != GameState.RUNNING || arena.isOver() || !canTrack(player)) {
            return;
        }
        HurtInfo hurt = hurts.computeIfAbsent(player.getUniqueId(), id -> new HurtInfo());
        if (e instanceof EntityDamageByEntityEvent) {
            Entity damager = ((EntityDamageByEntityEvent) e).getDamager();
            Player hited = null;
            if (damagerId != null) {
                hited = Bukkit.getPlayer(damagerId);
            } else if (damager instanceof Player) {
                hited = (Player) damager;
            } else if (damager instanceof Arrow && ((Arrow) damager).getShooter() instanceof Player) {
                hited = (Player) ((Arrow) damager).getShooter();
            } else if (damager instanceof Fireball && ((Fireball) damager).getShooter() instanceof Player) {
                hited = (Player) ((Fireball) damager).getShooter();
            } else if (damager instanceof TNTPrimed && ((TNTPrimed) damager).getSource() instanceof Player) {
                hited = (Player) ((TNTPrimed) damager).getSource();
            }
            if (hited != null && !hited.equals(player) && canTrack(hited)) {
                hurt.hited = hited.getUniqueId();
                hurt.pet = damagerId != null;
                if (damagerId != null) game.setPlayerDamager(player, hited);
            }
        }
        hurt.hitedtime = System.currentTimeMillis();
        hurt.hittype = e.getCause();
        hurt.hitedcache = hurt.hited;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onKilled(BedwarsPlayerKilledEvent e) {
        Player player = e.getPlayer();
        if (e.getGame() != game || player == null || game.getState() != GameState.RUNNING) return;
        HurtInfo hurt = hurts.get(player.getUniqueId());
        if (Config.isBedwarsXPEnabled) {
            boolean timeout = hurt == null || hurt.hitedtime == 0L
                    || System.currentTimeMillis() - hurt.hitedtime > Config.kill_vaild * 50L;
            if (timeout) return;
            Player originalKiller = hurt.pet ? Bukkit.getPlayer(hurt.hited) : e.getKiller();
            if (originalKiller == null || (hurt.pet && !canTrack(originalKiller))) return;
            kills.put(e, new KillInfo(originalKiller, false, true));
            return;
        }
        if (hurt == null) return;
        boolean timeout = hurt.hitedtime == 0L || System.currentTimeMillis() - hurt.hitedtime > Config.kill_vaild * 50L;
        UUID hited = timeout ? hurt.hitedcache : hurt.hited;
        if (hited == null) return;
        Player killer = Bukkit.getPlayer(hited);
        if (killer == null || killer.equals(player) || !canTrack(killer)) return;
        kills.put(e, new KillInfo(killer, timeout, timeout || hurt.hittype != DamageCause.FALL));
    }

    public KillInfo getKill(BedwarsPlayerKilledEvent e) {
        return e.getGame() == game ? kills.getOrDefault(e, EMPTY) : EMPTY;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKilledEnd(BedwarsPlayerKilledEvent e) {
        if (e.getGame() != game) return;
        kills.remove(e);
        reset(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        reset(e.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        reset(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBoardRespawn(BoardAddonPlayerRespawnEvent e) {
        if (e.getGame() == game) reset(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoined(BedwarsPlayerJoinedEvent e) {
        if (e.getGame() == game) removePlayer(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLeave(BedwarsPlayerLeaveEvent e) {
        if (e.getGame() == game) removePlayer(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        removePlayer(e.getPlayer());
    }

    private boolean canTrack(Player player) {
        return player.isOnline() && arena.isGamePlayer(game, player)
                && game.getPlayerTeam(player) != null && !game.isSpectator(player);
    }

    private void reset(Player player) {
        if (player == null) return;
        HurtInfo hurt = hurts.get(player.getUniqueId());
        if (hurt != null) {
            hurt.hited = null;
            hurt.hitedtime = 0L;
            hurt.hittype = null;
            hurt.pet = false;
        }
    }

    private void removePlayer(Player player) {
        if (player != null) {
            UUID id = player.getUniqueId();
            hurts.remove(id);
            hurts.values().removeIf(hurt -> id.equals(hurt.hited) || id.equals(hurt.hitedcache));
        }
    }

    public void onEnd() {
        HandlerList.unregisterAll(this);
        hurts.clear();
        kills.clear();
        damagers.clear();
    }

    private static class HurtInfo {
        private UUID hited;
        private UUID hitedcache;
        private long hitedtime;
        private DamageCause hittype;
        private boolean pet;
    }

    @Getter
    public static class KillInfo {
        private final Player killer;
        private final boolean timeout;
        private final boolean countKill;

        private KillInfo(Player killer, boolean timeout, boolean countKill) {
            this.killer = killer;
            this.timeout = timeout;
            this.countKill = countKill;
        }
    }
}
