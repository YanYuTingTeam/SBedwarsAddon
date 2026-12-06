package io.github.bedwarsrel.game;

public class PlayerSettings {

    private String playerName;

    public PlayerSettings() {
    }

    public PlayerSettings(String playerName) {
        this.playerName = playerName;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }
}
