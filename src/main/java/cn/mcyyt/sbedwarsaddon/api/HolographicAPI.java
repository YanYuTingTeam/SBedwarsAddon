package cn.mcyyt.sbedwarsaddon.api;

import cn.mcyyt.sbedwarsaddon.Main;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Hologram implementation based on real (marker) armor stands, so it works on
 * every server version supported by ScreamingBedwars without NMS code.
 */
public class HolographicAPI {

    /**
     * 原版 SBA 的全息使用正常大小的非 Marker 盔甲架(高 1.975 格), 所有调用方传入的 Y 都减去了约 1.25~1.75;
     * 本类改用 Marker 盔甲架(高度 0)避免碰撞箱挡交互, 因此文字全息需要补偿 +1.975 格高度,
     * 否则「保护你的床！」等全息会掉到床下面.
     */
    private static final double MARKER_TEXT_Y_COMPENSATION = 1.975D;

    private Location location;
    private String title;
    private List<ItemStack> equipment;
    private ArmorStand entity;
    @Getter
    private boolean removed;

    public HolographicAPI(Location loc, String title) {
        this.location = loc.clone();
        this.title = title;
        this.equipment = new ArrayList<ItemStack>();
        this.removed = false;
        spawn();
        Main.getInstance().getHolographicManager().addHolographic(this);
    }

    private void spawn() {
        if (location.getWorld() == null) {
            return;
        }
        try {
            Location spawnLoc = title != null
                    ? location.clone().add(0.0D, MARKER_TEXT_Y_COMPENSATION, 0.0D)
                    : location;
            entity = (ArmorStand) spawnLoc.getWorld().spawnEntity(spawnLoc, EntityType.ARMOR_STAND);
            entity.setVisible(false);
            entity.setGravity(false);
            entity.setSmall(true);
            entity.setMarker(true);
            entity.setBasePlate(false);
            entity.setSilent(true);
            entity.setInvulnerable(true);
            entity.setCanPickupItems(false);
            entity.setCustomNameVisible(title != null);
            if (title != null) {
                entity.setCustomName(title);
            }
        } catch (Throwable ignored) {
            entity = null;
        }
    }

    public List<Player> getPlayers() {
        List<Player> list = new ArrayList<Player>();
        if (entity == null || location.getWorld() == null) {
            return list;
        }
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) < 64 * 64) {
                list.add(player);
            }
        }
        return list;
    }

    public void setEquipment(List<ItemStack> equipment) {
        if (removed) {
            return;
        }
        this.equipment = new ArrayList<ItemStack>();
        this.equipment.addAll(equipment);
        if (entity != null) {
            ItemStack[] items = this.equipment.toArray(new ItemStack[0]);
            for (int i = 0; i < items.length && i < 5; i++) {
                ItemStack item = items[i];
                switch (i) {
                    case 0:
                        entity.getEquipment().setItemInMainHand(item);
                        break;
                    case 1:
                        entity.getEquipment().setBoots(item);
                        break;
                    case 2:
                        entity.getEquipment().setLeggings(item);
                        break;
                    case 3:
                        entity.getEquipment().setChestplate(item);
                        break;
                    case 4:
                        entity.getEquipment().setHelmet(item);
                        break;
                    default:
                        break;
                }
            }
        }
    }

    public Location getLocation() {
        return location.clone();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (removed) {
            return;
        }
        this.title = title;
        if (entity != null && !entity.isDead()) {
            entity.setCustomName(title);
            entity.setCustomNameVisible(title != null);
        }
    }

    public void display(Player player) {
        // the armor stand entity is visible to every player in range
    }

    public void destroy(Player player) {
        // nothing to do for a real entity
    }

    public void redisplay() {
        if (removed) {
            return;
        }
        if (entity == null || entity.isDead()) {
            spawn();
        }
    }

    public void remove() {
        if (removed) {
            return;
        }
        removed = true;
        if (entity != null && !entity.isDead()) {
            entity.remove();
        }
        entity = null;
        Main.getInstance().getHolographicManager().removeHolographic(this);
    }

    public void teleport(Location loc) {
        if (removed) {
            return;
        }
        this.location = loc.clone();
        if (entity != null && !entity.isDead()) {
            Location targetLoc = title != null
                    ? loc.clone().add(0.0D, MARKER_TEXT_Y_COMPENSATION, 0.0D)
                    : loc;
            entity.teleport(targetLoc);
        } else {
            spawn();
        }
    }

    public UUID getUniqueId() {
        return entity == null ? UUID.randomUUID() : entity.getUniqueId();
    }

    public List<Player> getViewers() {
        return getPlayers();
    }

    public static boolean isSupported() {
        return Bukkit.getVersion() != null;
    }
}
