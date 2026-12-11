package cn.mcyyt.sbedwarsaddon.statistics;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * 玩家持久化战绩统计模型（参考 BedwarsRel PlayerStatistic，扩展最终击杀与最高连杀）。
 */
@Getter
@Setter
public class PlayerStatistic {

    private UUID uuid;
    private String name;
    private int kills;
    private int finalKills;
    private int deaths;
    private int destroyedBeds;
    private int wins;
    private int loses;
    private int highestKillStreak;
    private int score;

    public PlayerStatistic(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name == null ? "" : name;
    }

    public int getTotalKills() {
        return kills + finalKills;
    }

    public int getGames() {
        return wins + loses;
    }

    public double getKD() {
        int totalKills = getTotalKills();
        if (deaths <= 0) {
            return round2(totalKills);
        }
        if (totalKills <= 0) {
            return 0.0D;
        }
        return round2((double) totalKills / (double) deaths);
    }

    public double getWinRate() {
        int games = getGames();
        if (games <= 0) {
            return 0.0D;
        }
        return round2(100.0D * (double) wins / (double) games);
    }

    public static double round2(double value) {
        return Math.round(value * 100.0D) / 100.0D;
    }
}
