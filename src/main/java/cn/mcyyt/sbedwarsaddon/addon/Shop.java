package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.api.HolographicAPI;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Shop {

    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    private final List<Villager> shops;
    private final List<HolographicAPI> titles;

    public Shop(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        shops = new ArrayList<>();
        titles = new ArrayList<>();
        if (Config.shop_enabled) {
            if (Config.game_shop_item.containsKey(game.getName())) {
                for (String loc : Config.game_shop_item.get(game.getName())) {
                    Location location = toLocation(loc);
                    if (location != null) {
                        shops.add(spawnShop(location.clone()));
                        if (!Config.shop_item_shop_name.get(0).isEmpty()) {
                            setTitle(location.clone().add(0, -0.1, 0), Config.shop_item_shop_name);
                        }
                    }
                }
            }
        }
    }

    public void onPlayerJoined(Player player) {
        if (game.getState() == GameState.RUNNING) {
            arena.getTasks().later(() -> {
                if (game.getState() == GameState.RUNNING && player.isOnline() && game.getPlayers().contains(player)) {
                    for (HolographicAPI holo : titles) {
                        holo.display(player);
                    }
                }
            }, 10L);
        }
    }

    private Villager spawnShop(Location location) {
        if (!location.getBlock().getChunk().isLoaded()) {
            location.getBlock().getChunk().load(true);
        }
        return (Villager) location.getWorld().spawnEntity(location, EntityType.VILLAGER);
    }

    /**
     * Is the given entity one of the shop NPCs spawned by this arena?
     */
    public boolean isShop(org.bukkit.entity.Entity entity) {
        if (entity == null) {
            return false;
        }
        for (Villager villager : shops) {
            if (villager.getUniqueId().equals(entity.getUniqueId())) {
                return true;
            }
        }
        return false;
    }

    private void setTitle(Location location, List<String> title) {
        Location loc = location.clone();
        if (!loc.getBlock().getChunk().isLoaded()) {
            loc.getBlock().getChunk().load(true);
        }
        List<String> list = new ArrayList<>(title);
        Collections.reverse(list);
        for (String line : list) {
            HolographicAPI holo = new HolographicAPI(loc, line);
            titles.add(holo);
            arena.getTasks().later(() -> {
                for (Player player : game.getPlayers()) {
                    holo.display(player);
                }
            }, 20L);
            loc.add(0, 0.3, 0);
        }
        arena.getTasks().repeat(task -> {
            if (game.getState() == GameState.RUNNING) {
                if (!loc.getBlock().getChunk().isLoaded()) {
                    loc.getBlock().getChunk().load(true);
                }
            } else {
                task.cancel();
            }
        }, 0L, 0L);
    }

    private Location toLocation(String loc) {
        try {
            String[] ary = loc.split(", ");
            if (Bukkit.getWorld(ary[0]) != null) {
                Location location = new Location(Bukkit.getWorld(ary[0]), Double.parseDouble(ary[1]), Double.parseDouble(ary[2]), Double.parseDouble(ary[3]));
                if (ary.length > 4) {
                    location.setYaw(Float.parseFloat(ary[4]));
                    location.setPitch(Float.parseFloat(ary[5]));
                }
                return location;
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    public void remove() {
        for (Villager villager : shops) {
            villager.remove();
        }
        for (HolographicAPI holo : titles) {
            holo.remove();
        }
    }
}
