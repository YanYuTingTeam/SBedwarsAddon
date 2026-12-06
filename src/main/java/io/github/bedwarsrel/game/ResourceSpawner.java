package io.github.bedwarsrel.game;

import org.bukkit.Location;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ResourceSpawner {

    private final Game game;
    private final org.screamingsandals.bedwars.api.game.ItemSpawner delegate;

    public ResourceSpawner(Game game, org.screamingsandals.bedwars.api.game.ItemSpawner delegate) {
        this.game = game;
        this.delegate = delegate;
    }

    public org.screamingsandals.bedwars.api.game.ItemSpawner getDelegate() {
        return delegate;
    }

    public Game getGame() {
        return game;
    }

    public String getName() {
        if (delegate.hasCustomName() && delegate.getCustomName() != null) {
            return delegate.getCustomName();
        }
        return delegate.getItemSpawnerType().getConfigKey();
    }

    public Location getLocation() {
        return delegate.getLocation();
    }

    /**
     * BedwarsRel stores the spawn interval in milliseconds (e.g. 10000 = 10s),
     * while ScreamingBedwars stores it in whole seconds (e.g. 3 = 3s). The addon
     * divides this value by 50 to convert it into ticks, so the value has to be
     * handed over in BedwarsRel's millisecond unit - otherwise a 1s spawner would
     * be reduced to 0 ticks and spawn a resource on every single tick.
     */
    public int getInterval() {
        int seconds = delegate.getItemSpawnerType().getInterval();
        double exactSeconds = seconds;
        try {
            org.bukkit.plugin.Plugin bedWars = org.bukkit.Bukkit.getPluginManager().getPlugin("BedWars");
            if (bedWars != null && bedWars.getConfig() != null) {
                // SCB 的 interval 允许小数(如 iron: 1.5), 通过 API 读出来会被截断成整数,
                // 这里直接读插件配置以保留小数精度
                exactSeconds = bedWars.getConfig().getDouble(
                        "resources." + delegate.getItemSpawnerType().getConfigKey() + ".interval", seconds);
            }
        } catch (Throwable ignored) {
        }
        int millis = (int) Math.round(exactSeconds * 1000.0D);
        return Math.max(1000, millis);
    }

    public double getSpread() {
        return delegate.getItemSpawnerType().getSpread();
    }

    public List<ItemStack> getResources() {
        List<ItemStack> result = new ArrayList<ItemStack>();
        result.add(delegate.getItemSpawnerType().getStack());
        return result;
    }

    public Team getTeam() {
        org.screamingsandals.bedwars.api.Team team = delegate.getTeam();
        if (team == null) {
            return null;
        }
        return game.getTeam(team.getName());
    }

    public boolean canContainItem(Inventory inventory, ItemStack itemStack) {
        if (inventory == null || itemStack == null) {
            return false;
        }
        if (inventory.firstEmpty() != -1) {
            return true;
        }
        for (ItemStack content : inventory.getContents()) {
            if (content != null && content.isSimilar(itemStack)
                    && content.getAmount() + itemStack.getAmount() <= content.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof ResourceSpawner)) {
            return false;
        }
        return delegate.equals(((ResourceSpawner) object).delegate);
    }

    @Override
    public int hashCode() {
        return delegate.hashCode();
    }
}
