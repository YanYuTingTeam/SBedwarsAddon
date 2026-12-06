package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.Team;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.config.Config;
import cn.mcyyt.sbedwarsaddon.events.BoardAddonDeathModeEvent;
import cn.mcyyt.sbedwarsaddon.utils.Utils;
import org.bukkit.*;
import org.bukkit.entity.Player;

import java.util.List;

public class DeathMode {

    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    @Getter
    private boolean enabledDeathMode = false;

    private WorldBorder originalWorldBorder;
    private Double originalSize;
    private Location originalCenter;


    public DeathMode(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
        saveOriginalWorldBorder();
    }

    public String getDeathmode_time() {
        return getDeathmode_time(game.getTimeLeft());
    }

    String getDeathmode_time(int timeLeft) {
        return !Config.deathmode_enabled || enabledDeathMode ? "0:00"
                : TimeTask.formatCountdown((long) timeLeft - Config.deathmode_gametime);
    }

    boolean enable() {
        String title = Config.deathmode_title;
        String subtitle = Config.deathmode_subtitle;
        String message = Config.deathmode_message;
        boolean explosion = Config.deathmode_explosion_effect;
        boolean shrinkBorder = Config.deathmode_border_enabled;
        int seconds = Config.deathmode_border_seconds;
        double targetSize = Config.deathmode_border_size;
        double damage = Config.deathmode_border_damage;
        int warningDistance = Config.deathmode_border_warningdistance;
        List<String> sound = Config.play_sound_sound_deathmode;

        BoardAddonDeathModeEvent event = new BoardAddonDeathModeEvent(game);
        Bukkit.getPluginManager().callEvent(event);
        if (!arena.getTimeTask().isRunning()) return true;
        if (event.isCancelled()) return false;

        enabledDeathMode = true;
        for (Player player : game.getPlayers()) {
            if (!title.isEmpty() || !subtitle.isEmpty()) {
                Utils.sendTitle(player, 0.5, 4.0, 0.5, title, subtitle);
            }
            if (!message.isEmpty()) {
                player.sendMessage(message);
            }
        }
        for (Team team : game.getTeams().values()) {
            destroyBlock(game, team, explosion);
        }
        PlaySound.playSound(game, sound);
        if (shrinkBorder) {
            startShrinking(seconds, targetSize, damage, warningDistance);
        }
        return true;
    }

    private void destroyBlock(Game game, Team team, boolean explosion) {
        if (team.getRunningTeam() != null) {
            // 交给 ScreamingBedwars 处理,保证床状态、计分板与提示消息同步
            game.destroyTargetBlock(team, explosion);
        } else {
            Material type = team.getTargetHeadBlock().getBlock().getType();
            if (type.equals(game.getTargetMaterial())) {
                team.getTargetHeadBlock().getBlock().setType(Material.AIR);
            }
        }
        if (explosion) {
            Location location = team.getTargetHeadBlock();
            location.getWorld().playEffect(location.add(0.5, 0.5, 0.5), Effect.EXPLOSION_HUGE, 0);
        }
    }

    public void startShrinking() {
        startShrinking(Config.deathmode_border_seconds, Config.deathmode_border_size,
                Config.deathmode_border_damage, Config.deathmode_border_warningdistance);
    }

    private void startShrinking(long seconds, double targetSize, double damage, int warningDistance) {
        World world = game.getLoc1().getWorld();
        Location loc1 = game.getLoc1();
        Location loc2 = game.getLoc2();
        // 计算中心点
        double centerX = (loc1.getX() + loc2.getX()) / 2;
        double centerZ = (loc1.getZ() + loc2.getZ()) / 2;
        // 计算初始边界的直径
        double sizeX = Math.abs(loc1.getX() - loc2.getX());
        double sizeZ = Math.abs(loc1.getZ() - loc2.getZ());
        double initialSize = Math.max(sizeX, sizeZ);
        WorldBorder border = world.getWorldBorder();

        // 设置初始边界
        border.setCenter(centerX, centerZ);
        border.setSize(initialSize);
        border.setDamageAmount(damage); // 边界外的伤害
        border.setWarningDistance(warningDistance); // 靠近边界开始警告

        border.setSize(targetSize, seconds);
    }

    private void saveOriginalWorldBorder() {
        World world = game.getRegion().getWorld();
        WorldBorder border = world.getWorldBorder();

        originalSize = border.getSize();
        originalCenter = new Location(world, border.getCenter().getX(), 0, border.getCenter().getZ());
        originalWorldBorder = border;
    }

    public void restoreOriginalWorldBorder() {
        if (originalWorldBorder != null && originalSize != null && originalCenter != null) {
            World world = game.getRegion().getWorld();
            WorldBorder border = world.getWorldBorder();

            border.setCenter(originalCenter.getX(), originalCenter.getZ());
            border.setSize(originalSize);
            border.setDamageAmount(0.5);
            border.setWarningDistance(5);
        }
    }

    public void onOver() {
        restoreOriginalWorldBorder();
    }
}
