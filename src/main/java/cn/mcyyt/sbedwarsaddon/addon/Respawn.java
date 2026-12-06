package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import io.github.bedwarsrel.game.Team;
import lombok.Getter;
import lombok.Setter;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.arena.ArenaTask;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.events.BoardAddonPlayerRespawnEvent;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class Respawn {

    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    private final List<Player> players;
    private final Map<Player, Long> protected_time;
    @Getter
    @Setter
    private int respawnTime = Config.respawn_respawn_delay;

    public Respawn(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        players = new ArrayList<>();
        protected_time = new HashMap<>();
    }

    public boolean isRespawning(Player player) {
        return players.contains(player);
    }

    private void addRespawningPlayer(Player player) {
        if (!players.contains(player)) {
            players.add(player);
        }
//        game.getPlayers().forEach(p -> {
//            hidePlayer(p, player);
//        });
        player.setGameMode(GameMode.SPECTATOR);
    }

    private void removeRespawningPlayer(Player player) {
        players.remove(player);
        game.getPlayers().forEach(p -> showPlayer(p, player));
    }

    public void onPlayerLeave(Player player) {
        removeRespawningPlayer(player);
        protected_time.remove(player);
    }

    public void onPlayerJoined(Player player) {
        players.forEach(p -> hidePlayer(player, p));
    }

    public void onRespawn(Player player, boolean rejoin) {
        Team team = game.getPlayerTeam(player);
        if (game.isSpectator(player)) {
            player.setGameMode(GameMode.SURVIVAL);
            arena.getTasks().later(() -> player.setGameMode(GameMode.SPECTATOR), 5L);
            return;
        }
        if (!Config.respawn_enabled || team == null || !game.getState().equals(GameState.RUNNING)
                || players.contains(player) || arena.isOver()) {
            return;
        }
        addRespawningPlayer(player);
        Location location = getSafeSpawnLocation(team.getSpawnLocation());
        arena.getTasks().later(() -> {
            if (!game.getState().equals(GameState.RUNNING)) {
                return;
            }
            if (!player.isOnline() || !players.contains(player)) {
                return;
            }
            player.setVelocity(new Vector(0, 0, 0));
            player.teleport(location);
            player.setAllowFlight(true);
            player.setFlying(true);
            arena.getTasks().repeat(new Consumer<ArenaTask>() {
                int respawntime = respawnTime;

                @Override
                public void accept(ArenaTask task) {
                    if (!player.isOnline()) {
                        task.cancel();
                        return;
                    }
                    if (!players.contains(player) || game.getPlayerTeam(player) == null) {
                        game.playerLeave(player,false);
                        return;
                    }
                    if (respawntime > 0) {
                        if (!Config.respawn_countdown_title.isEmpty() || !Config.respawn_countdown_subtitle.isEmpty()) {
                            Utils.sendTitle(player, 0.0, 1.5, 0.0, Config.respawn_countdown_title.replace("{respawntime}", String.valueOf(respawntime)), Config.respawn_countdown_subtitle.replace("{respawntime}", String.valueOf(respawntime)));
                        }
                        if (!Config.respawn_countdown_message.isEmpty()) {
                            player.sendMessage(Config.respawn_countdown_message.replace("{respawntime}", String.valueOf(respawntime)));
                        }
                    }
                    if (respawntime <= 0) {
                        task.cancel();
                        removeRespawningPlayer(player);
                        protected_time.put(player, System.currentTimeMillis());
                        player.teleport(location);
                        player.setVelocity(new Vector(0, 0, 0));
                        player.setAllowFlight(false);
                        player.setFallDistance(0);
                        player.setGameMode(GameMode.SURVIVAL);
                        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
                        player.setFoodLevel(20);
                        player.updateInventory();
                        Utils.clearTitle(player);
                        if (!Config.respawn_respawn_title.isEmpty() || !Config.respawn_respawn_subtitle.isEmpty()) {
                            Utils.sendTitle(player, 0.5, 1.5, 0.5, Config.respawn_respawn_title, Config.respawn_respawn_subtitle);
                        }
                        if (!Config.respawn_respawn_message.isEmpty()) {
                            player.sendMessage(Config.respawn_respawn_message);
                        }
                        int respawn_protectedTime = Config.respawn_protected_enabled ? Config.respawn_protected_time : 0;
                        if (respawn_protectedTime > 0) {
                            if (!Config.respawn_respawn_message_respawn.isEmpty())
                                player.sendMessage(ColorUtil.color(Config.respawn_respawn_message_respawn).replace("{bwprefix}", Config.bwrelPrefix).replace("{protectedTime}", String.valueOf(respawn_protectedTime)));
                        }
                        Bukkit.getPluginManager().callEvent(new BoardAddonPlayerRespawnEvent(game, player));
                        return;
                    }
                    respawntime--;
                }
            }, 0L, 20L);
        }, 1L);
    }

    public void onDamage(EntityDamageEvent e) {
        Player player = (Player) e.getEntity();
        if (!protected_time.containsKey(player)) {
            return;
        }
        int respawn_protectedTime = Config.respawn_protected_enabled ? Config.respawn_protected_time * 1000 : 0;
        if ((System.currentTimeMillis() - protected_time.get(player)) < respawn_protectedTime) {
            e.setCancelled(true);
            return;
        }
        protected_time.remove(player);
    }

    /**
     * 判断是否需要取消攻击
     *
     * @param player  攻击者
     * @param damager 被攻击者
     * @return true 需要取消事件.
     */
    public boolean onPlayerAttack(Player player, Player damager) {
        int respawn_protectedTime = Config.respawn_protected_enabled ? Config.respawn_protected_time * 1000 : 0;
        // 检查被攻击玩家是否在保护时间内
        if (protected_time.containsKey(player)) {
            long currentTime = System.currentTimeMillis();
            long timePassed = currentTime - protected_time.get(player);

            if (timePassed < respawn_protectedTime) {
                int remainingSeconds = (int) Math.ceil((respawn_protectedTime - timePassed) / 1000.0);

                if (!Config.respawn_respawn_message_attack_protected.isEmpty()) {
                    String message = ColorUtil.color(Config.respawn_respawn_message_attack_protected)
                            .replace("{bwprefix}", Config.bwrelPrefix)
                            .replace("{protectedTime}", String.valueOf(remainingSeconds));
                    damager.sendMessage(message);
                }
                return true;
            }
            protected_time.remove(player);
        }

        // 检查攻击玩家是否在保护时间内
        if (protected_time.containsKey(damager)) {
            long currentTime = System.currentTimeMillis();
            long timePassed = currentTime - protected_time.get(damager);

            if (timePassed < respawn_protectedTime) {
                int remainingSeconds = (int) Math.ceil((respawn_protectedTime - timePassed) / 1000.0);

                if (!Config.respawn_respawn_message_has_protected.isEmpty()) {
                    String message = ColorUtil.color(Config.respawn_respawn_message_has_protected)
                            .replace("{bwprefix}", Config.bwrelPrefix)
                            .replace("{protectedTime}", String.valueOf(remainingSeconds));
                    damager.sendMessage(message);
                }
                return true;
            }
            protected_time.remove(damager);
        }
        return false;
    }


    private void hidePlayer(Player p1, Player p2) {
        if (p1.getUniqueId().equals(p2.getUniqueId())) {
            return;
        }
        if (BedwarsRel.getInstance().getCurrentVersion().startsWith("v1_12")) {
            p1.hidePlayer(Main.getInstance(), p2);
        } else {
            p1.hidePlayer(p2);
        }
    }

    private void showPlayer(Player p1, Player p2) {
        if (p1.getUniqueId().equals(p2.getUniqueId())) {
            return;
        }
        if (BedwarsRel.getInstance().getCurrentVersion().startsWith("v1_12")) {
            p1.showPlayer(Main.getInstance(), p2);
        } else {
            p1.showPlayer(p2);
        }
    }

    public Location getSafeSpawnLocation(Location original) {
        if (original == null) return null;

        World world = original.getWorld();
        int x = original.getBlockX();
        int z = original.getBlockZ();
        int startY = original.getBlockY();

        Block originalHead = original.clone().add(0, 1, 0).getBlock();
        if (!originalHead.getType().isSolid()) {
            return original.clone();
        }

        for (int y = startY + 1; y <= world.getMaxHeight() - 1; y++) {
            Location loc = new Location(world, x, y, z);
            Block headBlock = loc.clone().add(0, 1, 0).getBlock();

            if (!headBlock.getType().isSolid()) {
                loc.setYaw(original.getYaw());
                loc.setPitch(original.getPitch());
                return loc;
            }
        }

        return original.clone();
    }
}
