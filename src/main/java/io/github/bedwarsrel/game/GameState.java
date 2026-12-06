package io.github.bedwarsrel.game;

import org.screamingsandals.bedwars.api.game.GameStatus;

public enum GameState {

    STOPPED("stopped"),
    WAITING("waiting"),
    RUNNING("running");

    private final String name;

    GameState(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public boolean isRunning() {
        return this == RUNNING;
    }

    public boolean isWaiting() {
        return this == WAITING;
    }

    public boolean isStopped() {
        return this == STOPPED;
    }

    public static GameState fromStatus(GameStatus status) {
        if (status == null) {
            return STOPPED;
        }
        switch (status) {
            case RUNNING:
                return RUNNING;
            case WAITING:
                return WAITING;
            case GAME_END_CELEBRATING:
                return RUNNING;
            default:
                return STOPPED;
        }
    }
}
