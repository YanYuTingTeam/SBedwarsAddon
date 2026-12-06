package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import io.github.bedwarsrel.game.Team;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import cn.mcyyt.sbedwarsaddon.utils.PlaceholderAPIUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Collection;

public class ChatFormat implements Listener {

    private String formatMessage(Player player, String template, String message) {
        String formatted = ColorUtil.color(PlaceholderAPIUtil.setPlaceholders(player, template));
        Team team = getGame(player).getPlayerTeam(player);
        formatted = formatted.replace("{player}", player.getName())
                .replace("{message}", message);
        if (team != null) {
            formatted = formatted.replace("{color}", team.getChatColor() + "")
                    .replace("{team}", team.getName());
        }
        return formatted;
    }

    private Game getGame(Player player) {
        return BedwarsRel.getInstance().getGameManager().getGameOfPlayer(player);
    }

    private void broadcast(Game game, Collection<Player> recipients, String message) {
        Bukkit.getLogger().info(game.getName() + " > " + message);
        for (Player p : recipients) {
            p.sendMessage(message);
        }
    }

    @EventHandler
    public void onCmd(PlayerCommandPreprocessEvent e) {
        if (!Config.chat_format_enabled || !Config.chat_format_chat_all) {
            return;
        }
        Player player = e.getPlayer();
        Game game = getGame(player);
        if (game == null || game.getState() != GameState.RUNNING || game.isSpectator(player)) {
            return;
        }
        String msg = e.getMessage();
        if (msg.length() <= 7 || !msg.startsWith("/shout ")) {
            return;
        }
        e.setCancelled(true);
        broadcast(game, game.getPlayers(), formatMessage(player, Config.chat_format_ingame_all, msg.substring(7)));
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        if (!Config.chat_format_enabled) {
            return;
        }
        Player player = e.getPlayer();
        Game game = getGame(player);
        if (game == null) {
            return;
        }
        e.setCancelled(true);
        GameState state = game.getState();
        if (state == GameState.WAITING) {
            handleLobbyChat(player, game, e.getMessage());
        } else if (state == GameState.RUNNING) {
            handleGameChat(player, game, e.getMessage());
        }
    }

    private void handleLobbyChat(Player player, Game game, String message) {
        if (!Config.chat_format_chat_lobby) {
            return;
        }
        Team team = game.getPlayerTeam(player);
        if (team == null) {
            broadcast(game, game.getPlayers(), formatMessage(player, Config.chat_format_lobby, message));
        } else {
            broadcast(game, game.getPlayers(), formatMessage(player, Config.chat_format_lobby_team, message));
        }
    }

    private void handleGameChat(Player player, Game game, String message) {
        if (game.isSpectator(player)) {
            if (Config.chat_format_chat_spectator) {
                broadcast(game, game.getPlayers(), formatMessage(player, Config.chat_format_spectator, message));
            }
            return;
        }
        Arena arena = Main.getInstance().getArenaManager().getArena(game.getName());
        if ((arena != null && arena.isChatOver()) || game.getCycle().isEndGameRunning()) {
            broadcast(game, game.getPlayers(), formatMessage(player, Config.chat_format_ingame, message));
            return;
        }
        if (Config.chat_format_chat_all) {
            String prefix = findPrefix(message);
            if (prefix != null) {
                broadcast(game, game.getPlayers(), formatMessage(player, Config.chat_format_ingame_all, message.substring(prefix.length())));
                return;
            }
        }
        broadcast(game, game.getPlayerTeam(player).getPlayers(), formatMessage(player, Config.chat_format_ingame, message));
    }

    private String findPrefix(String message) {
        for (String prefix : Config.chat_format_all_prefix) {
            if (message.startsWith(prefix)) {
                return prefix;
            }
        }
        return null;
    }
}
