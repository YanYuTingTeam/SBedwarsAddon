package io.github.bedwarsrel.events;

import io.github.bedwarsrel.game.Game;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.function.Function;

public class BedwarsPlayerKilledEvent extends Event {

    private static final HandlerList handlers = new HandlerList();
    private final Game game;
    private final Player player;
    private final Player killer;
    private Function<Player, String> message;

    public BedwarsPlayerKilledEvent(Game game, Player player, Player killer) {
        this.game = game;
        this.player = player;
        this.killer = killer;
    }

    public Game getGame() {
        return game;
    }

    public Player getPlayer() {
        return player;
    }

    public Player getKiller() {
        return killer;
    }

    public Function<Player, String> getMessage() {
        return message;
    }

    public void setMessage(Function<Player, String> message) {
        this.message = message;
    }

    public void setMessage(String message) {
        this.message = player1 -> message;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
