package io.github.bedwarsrel.events;

import io.github.bedwarsrel.game.Game;
import org.bukkit.command.CommandSender;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class BedwarsOpenTeamSelectionEvent extends Event implements Cancellable {

    private static final HandlerList handlers = new HandlerList();
    private final Game game;
    private final CommandSender player;
    private boolean cancelled;

    public BedwarsOpenTeamSelectionEvent(Game game, CommandSender player) {
        this.game = game;
        this.player = player;
    }

    public Game getGame() {
        return game;
    }

    public CommandSender getPlayer() {
        return player;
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
