package cn.mcyyt.sbedwarsaddon.listener;

import io.github.bedwarsrel.events.BedwarsPlayerKilledEvent;
import io.github.bedwarsrel.events.BedwarsPlayerLeaveEvent;
import io.github.bedwarsrel.events.BedwarsTargetBlockDestroyedEvent;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.Team;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.addon.HurtTracker;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.BedwarsUtil;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import cn.mcyyt.sbedwarsaddon.utils.PlaceholderAPIUtil;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class GameMessageListener implements Listener {

    private static String getTeamName(Team team) {
        return team != null ? team.getDisplayName() : "";
    }

    private static String getTeamColor(Team team) {
        return team != null ? team.getChatColor().toString() : ChatColor.GRAY.toString();
    }

    private static String getTeamString(Team team, ChatColor cc163com) {
        if (team == null) return "";
        return cc163com + "(" + team.getDisplayName() + cc163com + ")";
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onKill(BedwarsPlayerKilledEvent e) {
        if (!Config.killed_chat_enabled) {
            return;
        }
        Player player = e.getPlayer();
        Game game = e.getGame();
        if (game == null || player == null) {
            return;
        }
        Team playerTeam = game.getPlayerTeam(player);
        String finalkilled;
        if (game.isSpectator(player) || (playerTeam != null && playerTeam.isDead(game))) {
            finalkilled = ColorUtil.color(Config.killed_chat_final);
        } else {
            finalkilled = "";
        }
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        HurtTracker.KillInfo kill = arena == null ? null : arena.getHurtTracker().getKill(e);
        Player killer = kill == null ? null : kill.getKiller();
        if (killer == null || kill.isTimeout()) {
            e.setMessage(target -> {
                String string = Config.killed_chat_death
                        .replace("{bwprefix}", Config.bwrelPrefix)
                        .replace("{playerTeamString}", getTeamString(playerTeam, ChatColor.GOLD))
                        .replace("{playerTeamColor}", getTeamColor(playerTeam))
                        .replace("{playerTeam}", getTeamName(playerTeam))
                        .replace("{player}", player.getDisplayName())
                        .replace("{final}", finalkilled);
                string = PlaceholderAPIUtil.replacePlaceholdersWithPrefix(string, "{player:", player);
                return ColorUtil.color(string);
            });
            return;
        }

        Team killerTeam = game.getPlayerTeam(killer);
        e.setMessage(target -> {
            String string = Config.killed_chat_message
                    .replace("{bwprefix}", Config.bwrelPrefix)
                    .replace("{playerTeamString}", getTeamString(playerTeam, ChatColor.GOLD))
                    .replace("{killerTeamString}", getTeamString(killerTeam, ChatColor.GOLD))
                    .replace("{playerTeamColor}", getTeamColor(playerTeam))
                    .replace("{killerTeamColor}", getTeamColor(killerTeam))
                    .replace("{playerTeam}", getTeamName(playerTeam))
                    .replace("{killerTeam}", getTeamName(killerTeam))
                    .replace("{hearts}", BedwarsUtil.getHealthsString(killer))
                    .replace("{player}", player.getDisplayName())
                    .replace("{killer}", killer.getDisplayName())
                    .replace("{final}", finalkilled);
            string = PlaceholderAPIUtil.replacePlaceholdersWithPrefix(string, "{player:", player);
            string = PlaceholderAPIUtil.replacePlaceholdersWithPrefix(string, "{killer:", killer);
            return ColorUtil.color(string);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBedDestoryed(BedwarsTargetBlockDestroyedEvent e) {
        if (!Config.bedbreak_chat_enabled) {
            return;
        }
        Player player = e.getPlayer();
        Game game = e.getGame();
        if (game == null || player == null) {
            return;
        }
        Team playerTeam = game.getPlayerTeam(player);
        Team breakTeam = e.getTeam();
        if (breakTeam == null) return;

        e.setMessage(target -> {
            String string = Config.bedbreak_chat_message
                    .replace("{bwprefix}", Config.bwrelPrefix)
                    .replace("{playerTeamString}", getTeamString(playerTeam, ChatColor.RED))
                    .replace("{playerTeamColor}", getTeamColor(playerTeam))
                    .replace("{playerTeam}", getTeamName(playerTeam))
                    .replace("{player}", player.getDisplayName())
                    .replace("{deathTeam}", getTeamName(breakTeam))
                    .replace("{deathTeamColor}", getTeamColor(breakTeam));
            string = PlaceholderAPIUtil.setPlaceholders(player, string);
            return ColorUtil.color(string);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerLeave(BedwarsPlayerLeaveEvent e) {
        if (!Config.quit_chat_enabled) {
            return;
        }
        if (e.getMessage() == null) return;
        Player player = e.getPlayer();
        Game game = e.getGame();
        if (game == null) {
            return;
        }
        Team playerTeam = e.getTeam();

        e.setMessage(target -> {
            String string = Config.quit_chat_message
                    .replace("{bwprefix}", Config.bwrelPrefix)
                    .replace("{playerTeamString}", getTeamString(playerTeam, ChatColor.RED))
                    .replace("{playerTeamColor}", getTeamColor(playerTeam))
                    .replace("{playerTeam}", getTeamName(playerTeam))
                    .replace("{player}", player.getDisplayName());
            string = PlaceholderAPIUtil.setPlaceholders(player, string);
            return ColorUtil.color(string);
        });
    }
}
