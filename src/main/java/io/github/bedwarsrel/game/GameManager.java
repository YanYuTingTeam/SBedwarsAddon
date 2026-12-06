package io.github.bedwarsrel.game;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.screamingsandals.bedwars.api.BedwarsAPI;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class GameManager {

    private final Map<String, Game> games = new HashMap<String, Game>();

    public ArrayList<Game> getGames() {
        ArrayList<Game> result = new ArrayList<Game>();
        for (org.screamingsandals.bedwars.api.game.Game game : BedwarsAPI.getInstance().getGames()) {
            result.add(wrap(game));
        }
        return result;
    }

    public Game wrap(org.screamingsandals.bedwars.api.game.Game delegate) {
        if (delegate == null) {
            return null;
        }
        String name = delegate.getName();
        Game existing = games.get(name);
        if (existing != null && existing.getDelegate().equals(delegate)) {
            return existing;
        }
        Game game = new Game(delegate);
        games.put(name, game);
        return game;
    }

    public Game getGame(String name) {
        if (name == null) {
            return null;
        }
        org.screamingsandals.bedwars.api.game.Game delegate = BedwarsAPI.getInstance().getGameByName(name);
        if (delegate == null) {
            games.remove(name);
            return null;
        }
        return wrap(delegate);
    }

    public Game getGameOfPlayer(Player player) {
        if (player == null) {
            return null;
        }
        return wrap(BedwarsAPI.getInstance().getGameOfPlayer(player));
    }

    public Game getGameByLocation(Location location) {
        if (location == null) {
            return null;
        }
        for (org.screamingsandals.bedwars.api.game.Game game : BedwarsAPI.getInstance().getGames()) {
            if (game.isLocationInArena(location)) {
                return wrap(game);
            }
        }
        return null;
    }

    public void addGamePlayer(Player player, Game game) {
        if (player == null || game == null) {
            return;
        }
        game.getDelegate().joinToGame(player);
    }

    public void removeGame(Game game) {
        if (game != null) {
            games.remove(game.getName());
        }
    }
}
