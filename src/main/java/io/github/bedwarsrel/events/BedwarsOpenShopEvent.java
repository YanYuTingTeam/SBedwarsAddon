package io.github.bedwarsrel.events;

import io.github.bedwarsrel.game.Game;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class BedwarsOpenShopEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();
    private final Game game;
    private final CommandSender player;
    private final Object itemshop;
    private final Entity entity;
    private boolean cancelled;

    public BedwarsOpenShopEvent(Game game, CommandSender player, Object itemshop, Entity entity) {
        this.game = game;
        this.player = player;
        this.itemshop = itemshop;
        this.entity = entity;
    }

    public Game getGame() {
        return game;
    }

    public CommandSender getPlayer() {
        return player;
    }

    public Object getItemshop() {
        return itemshop;
    }

    public Entity getEntity() {
        return entity;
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
