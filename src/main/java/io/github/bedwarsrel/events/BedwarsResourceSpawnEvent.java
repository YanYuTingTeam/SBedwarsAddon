package io.github.bedwarsrel.events;

import io.github.bedwarsrel.game.Game;
import org.bukkit.Location;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;

public class BedwarsResourceSpawnEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();
    private final Game game;
    private final Location location;
    private ItemStack resource;
    private boolean cancelled;

    public BedwarsResourceSpawnEvent(Game game, Location location, ItemStack resource) {
        this.game = game;
        this.location = location;
        this.resource = resource;
    }

    public Game getGame() {
        return game;
    }

    public Location getLocation() {
        return location;
    }

    public ItemStack getResource() {
        return resource;
    }

    public void setResource(ItemStack resource) {
        this.resource = resource;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
