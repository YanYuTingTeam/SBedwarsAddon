package io.github.bedwarsrel.game;

public class GameLobbyCountdown {

    private final Game game;

    public GameLobbyCountdown(Game game) {
        this.game = game;
    }

    public int getCounter() {
        return game.getDelegate().getCountdown();
    }

    public int getLobbytime() {
        int countdown = game.getDelegate().getCountdown();
        return countdown <= 0 ? 60 : countdown;
    }

    public Game getGame() {
        return game;
    }
}
