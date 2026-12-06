package cn.mcyyt.sbedwarsaddon.utils;

import io.github.bedwarsrel.BedwarsRel;
import ldcr.BedwarsXP.api.XPManager;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.Team;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;

public class BedwarsUtil {

    public static boolean isRespawning(Player player) {
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null) {
            return false;
        }
        return isRespawning(game, player);
    }

    public static boolean isRespawning(Game game, Player player) {
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if (arena == null) {
            return false;
        }
        return arena.getRespawn().isRespawning(player);
    }

    public static boolean isSpectator(Player player) {
        Game game = BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
        if (game == null) {
            return false;
        }
        return isSpectator(game, player);
    }

    public static boolean isSpectator(Game game, Player player) {
        return game.isSpectator(player) || isRespawning(game, player);
    }

    public static boolean isDieOut(Game game, Team team) {
        if (!team.isDead(game)) {
            return false;
        }
        for (Player player : team.getPlayers()) {
            if (!game.isSpectator(player)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isXpMode(Game game) {
        return Config.isBedwarsXPEnabled && ldcr.BedwarsXP.Config.isGameEnabledXP(game.getName());
    }

    public static int getPlayerXP(Game game, Player player) {
        if (!isXpMode(game)) return -1;
        return XPManager.getXPManager(game.getName()).getXP(player);
    }

    public static String getHealthsString(Player player) {
        String hearts = "";
        DecimalFormat format = new DecimalFormat("#");
        double health = player.getHealth() / player.getMaxHealth() * player.getHealthScale();
        if (!BedwarsRel.getInstance().getBooleanConfig("hearts-in-halfs", true)) {
            format = new DecimalFormat("#.#");
            health /= 2.0;
        }
        if (BedwarsRel.getInstance().getBooleanConfig("hearts-on-death", true)) {
            hearts = "[" + ChatColor.RED + "❤" + format.format(health) + ChatColor.GOLD + "]";
        }
        return hearts;
    }
}
