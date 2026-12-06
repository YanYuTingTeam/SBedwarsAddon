package io.github.bedwarsrel;

import io.github.bedwarsrel.game.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Compatibility facade of the BedwarsRel API on top of ScreamingBedwars.
 * <p>
 * Only the members used by the addon are implemented. The class never gets
 * registered as a Bukkit plugin, it is a plain singleton helper.
 */
public class BedwarsRel {

    private static BedwarsRel instance;

    private final GameManager gameManager = new GameManager();
    private FileConfiguration config;

    public static BedwarsRel getInstance() {
        if (instance == null) {
            instance = new BedwarsRel();
        }
        return instance;
    }

    public Server getServer() {
        return Bukkit.getServer();
    }

    /**
     * Returns the NMS package version of the running server, e.g. {@code v1_12_R1}.
     * On servers without versioned packages (1.17+) a 1.16 style value is returned
     * so that old "startsWith" branches behave like modern ones.
     */
    public String getCurrentVersion() {
        try {
            String version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
            if (version.startsWith("v1_")) {
                return version;
            }
        } catch (Throwable ignored) {
        }
        return "v1_16_R3";
    }

    public int getMaxLength() {
        return 3600;
    }

    public FileConfiguration getConfig() {
        if (config == null) {
            config = new YamlConfiguration();
            config.set("gamelength", 60);
            config.set("hearts-on-death", true);
            config.set("keep-inventory-on-death", false);
            config.set("friendlybreak", false);
            config.set("chat-prefix", "");
            try {
                for (String key : BedwarsAddonConfigSpawnerTypes.keys()) {
                    config.set("resource." + key + ".name", key);
                }
            } catch (Throwable ignored) {
            }
            if (!config.isConfigurationSection("resource")) {
                for (String key : new String[]{"iron", "gold", "diamond", "emerald", "bronze", "custom", "anchor"}) {
                    config.set("resource." + key + ".name", key);
                }
            }
        }
        return config;
    }

    public void saveConfig() {
        // nothing to persist, ScreamingBedwars owns its own configuration
    }

    public boolean getBooleanConfig(String key, boolean def) {
        FileConfiguration configuration = getConfig();
        if (configuration.contains(key)) {
            return configuration.getBoolean(key, def);
        }
        return def;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public boolean isBungee() {
        return false;
    }

    public boolean isRedisMatch() {
        return false;
    }

    public static String _l(CommandSender sender, String key) {
        if ("lobby.chooseteam".equals(key)) {
            return ChatColor.GREEN + "选择队伍";
        }
        String value = LANGUAGE.get(key);
        return value == null ? key : ChatColor.translateAlternateColorCodes('&', value);
    }

    private static final java.util.Map<String, String> LANGUAGE = new java.util.HashMap<String, String>();

    static {
        LANGUAGE.put("lobby.chooseteam", "&a选择队伍");
    }

    /**
     * Helper that only exists so that {@link #getConfig()} can prefill the
     * resource section from the ScreamingBedwars spawner types.
     */
    private static final class BedwarsAddonConfigSpawnerTypes {
        static java.util.Set<String> keys() {
            java.util.Set<String> result = new java.util.LinkedHashSet<String>();
            try {
                for (org.screamingsandals.bedwars.api.game.ItemSpawnerType type
                        : org.screamingsandals.bedwars.api.BedwarsAPI.getInstance().getItemSpawnerTypes()) {
                    result.add(type.getConfigKey());
                }
            } catch (Throwable ignored) {
            }
            return result;
        }
    }
}
