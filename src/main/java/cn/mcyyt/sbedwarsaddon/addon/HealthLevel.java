package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.game.Game;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.events.BoardAddonSetHealthEvent;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

public class HealthLevel {

    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    @Getter
    private Integer nowHealth;

    public HealthLevel(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        nowHealth = 20;
        if (Config.sethealth_start_enabled) {
            nowHealth = Config.sethealth_start_health;
            for (Player player : game.getPlayers()) {
                player.setMaxHealth(Config.sethealth_start_health);
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    public Map<String, String> getLevelTime() {
        return arena.getTimeTask().healthCountdowns();
    }

    void applyStage(int maxHealth, String title, String subtitle, String message, List<String> sound) {
        BoardAddonSetHealthEvent event = new BoardAddonSetHealthEvent(game);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !arena.getTimeTask().isRunning()) return;

        nowHealth = maxHealth;
        for (Player player : game.getPlayers()) {
            double increase = maxHealth - player.getMaxHealth();
            player.setMaxHealth(maxHealth);
            if (increase > 0) {
                player.setHealth(Math.min(player.getHealth() + increase, maxHealth));
            }

            if (title != null && !title.isEmpty() || subtitle != null && !subtitle.isEmpty()) {
                Utils.sendTitle(player, 0.5, 2.5, 0.5, title, subtitle);
            }
            if (message != null && !message.isEmpty()) {
                player.sendMessage(ColorUtil.color(message));
            }
        }

        PlaySound.playSound(game, sound);
    }
}
