package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.events.BedwarsResourceSpawnEvent;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.ResourceSpawner;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.arena.ArenaTask;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.events.BoardAddonResourceUpgradeEvent;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ResourceUpgrade {

    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    private final Map<Material, Integer> interval;
    private final Map<Material, Integer> spawn_time;
    private final Map<Material, String> levels;
    @Getter
    private final Map<String, Boolean> resourcePointFirstSpawn = new HashMap<>();

    public ResourceUpgrade(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        this.interval = new HashMap<>();
        this.spawn_time = new HashMap<>();
        this.levels = new HashMap<>();

        // 初始化每个资源点的等级和初始间隔
        for (ResourceSpawner spawner : game.getResourceSpawners()) {
            for (ItemStack itemStack : spawner.getResources()) {
                levels.put(itemStack.getType(), "I");
                interval.put(itemStack.getType(), spawner.getInterval() / 50);
            }
            Location sloc = spawner.getLocation();
            for (ItemStack itemStack : spawner.getResources()) {
                arena.getTasks().repeat(new Consumer<ArenaTask>() {
                    final Location loc = new Location(sloc.getWorld(), sloc.getX(), sloc.getY(), sloc.getZ());
                    int i = 0;

                    @Override
                    public void accept(ArenaTask task) {
                        spawn_time.put(itemStack.getType(), ((i / 20) + 1));
                        if (i <= 0) {
                            i = interval.get(itemStack.getType());
                            int es = 0;
                            for (Entity entity : loc.getWorld().getNearbyEntities(loc, 2, 2, 2)) {
                                if (entity instanceof Item) {
                                    Item item = (Item) entity;
                                    if (item.getItemStack().getType().equals(itemStack.getType())) {
                                        es += item.getItemStack().getAmount();
                                    }
                                }
                            }
                            boolean drop = true;
                            if (Config.resourcelimit_enabled) {
                                for (String[] rl : Config.resourcelimit_limit) {
                                    if (rl[0].equals(itemStack.getType().name()) && es >= Integer.parseInt(rl[1])) {
                                        drop = false;
                                    }
                                }
                            }
                            Block block = loc.getBlock();
                            boolean inchest = block.getType().equals(Material.CHEST) && BedwarsRel.getInstance().getBooleanConfig("spawn-resources-in-chest", true);
                            if (drop || inchest) {
                                BedwarsResourceSpawnEvent event = new BedwarsResourceSpawnEvent(game, loc, itemStack.clone());
                                Bukkit.getPluginManager().callEvent(event);
                                if (!event.isCancelled()) {
                                    if (inchest && spawner.canContainItem(((Chest) block.getState()).getInventory(), itemStack)) {
                                        ((Chest) block.getState()).getInventory().addItem(itemStack.clone());
                                    } else if (drop) {
                                        Item item = loc.getWorld().dropItem(loc.clone().add(0, 0, 0), itemStack);
                                        item.setPickupDelay(0);
                                        Vector vector = item.getVelocity();
                                        vector.multiply(spawner.getSpread());
                                        item.setVelocity(vector);
                                    }
                                }
                            }
                        }
                        i--;
                    }
                }, 0L, 1L);
            }
        }
    }

    void applyStage(List<String> upgrades, String title, String subtitle, String message, List<String> sound) {
        BoardAddonResourceUpgradeEvent event = new BoardAddonResourceUpgradeEvent(game, new ArrayList<>(upgrades));
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !arena.getTimeTask().isRunning()) return;

        for (String upgrade : event.getUpgrade()) {
            String[] fields = upgrade.split(",");
            Material material = Material.valueOf(fields[0]);
            if (levels.containsKey(material)) {
                int ticks = Integer.parseInt(fields[1]);
                levels.put(material, getLevel(levels.get(material)));
                interval.put(material, ticks);
            }
        }

        for (Player player : game.getPlayers()) {
            if (message != null && !message.isEmpty()) {
                player.sendMessage(ColorUtil.color(message));
            }
            if (title != null && !title.isEmpty() || subtitle != null && !subtitle.isEmpty()) {
                Utils.sendTitle(player, 0.0, 3.0, 0.0, title, subtitle);
            }
        }
        PlaySound.playSound(game, sound);

        if (Config.resource_no_drop_on_first_spawn) {
            resourcePointFirstSpawn.clear();
        }
    }

    public Map<String, String> getUpgTime() {
        return arena.getTimeTask().resourceCountdowns();
    }

    public Map<Material, Integer> getSpawnTime() {
        return spawn_time;
    }

    public Map<Material, String> getLevel() {
        return levels;
    }

    private String getLevel(String level) {
        switch (level) {
            case "I":
                return "II";
            case "II":
                return "III";
            case "III":
                return "IV";
            case "IV":
                return "V";
            case "V":
                return "VI";
            case "VI":
                return "VII";
            case "VII":
                return "VIII";
            case "VIII":
                return "IX";
            case "IX":
            case "X":
                return "X";
            default:
                return "I";
        }
    }
}
