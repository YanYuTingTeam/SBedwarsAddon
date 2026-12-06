package io.github.bedwarsrel.game;

public class GameCycle {

    private final Game game;

    public GameCycle(Game game) {
        this.game = game;
    }

    public void checkGameOver() {
        game.checkGameOver();
    }

    public boolean isEndGameRunning() {
        return game.getState() == GameState.RUNNING
                && game.getDelegate().getStatus() == org.screamingsandals.bedwars.api.game.GameStatus.GAME_END_CELEBRATING;
    }
}
