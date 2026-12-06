package io.github.bedwarsrel.game;

import org.bukkit.ChatColor;
import org.bukkit.DyeColor;

import java.util.Locale;

/**
 * 与 BedwarsRel 原版一致的队伍颜色表。
 * 原版是按羊毛/染料色映射聊天颜色的（例如“淡蓝队”= &9、“蓝队”= &1），
 * 这里按 ScreamingBedwars 的颜色名给出同样的视觉结果。
 */
public enum TeamColor {

    WHITE(ChatColor.WHITE, DyeColor.WHITE, "白", "white"),
    ORANGE(ChatColor.GOLD, DyeColor.ORANGE, "橙", "orange"),
    MAGENTA(ChatColor.DARK_PURPLE, DyeColor.MAGENTA, "品红", "magenta"),
    LIGHT_BLUE(ChatColor.BLUE, DyeColor.LIGHT_BLUE, "淡蓝", "light_blue", "lightblue", "aqua"),
    YELLOW(ChatColor.YELLOW, DyeColor.YELLOW, "黄", "yellow"),
    LIME(ChatColor.GREEN, DyeColor.LIME, "绿", "lime"),
    PINK(ChatColor.LIGHT_PURPLE, DyeColor.PINK, "粉", "pink"),
    GRAY(ChatColor.DARK_GRAY, DyeColor.GRAY, "深灰", "gray", "grey"),
    LIGHT_GRAY(ChatColor.GRAY, DyeColor.SILVER, "灰", "light_gray", "lightgray", "silver"),
    CYAN(ChatColor.AQUA, DyeColor.CYAN, "青", "cyan"),
    PURPLE(ChatColor.DARK_PURPLE, DyeColor.PURPLE, "紫", "purple", "dark_purple"),
    BLUE(ChatColor.DARK_BLUE, DyeColor.BLUE, "蓝", "blue"),
    BROWN(ChatColor.DARK_RED, DyeColor.BROWN, "棕", "brown"),
    GREEN(ChatColor.DARK_GREEN, DyeColor.GREEN, "深绿", "dark_green"),
    RED(ChatColor.RED, DyeColor.RED, "红", "red"),
    BLACK(ChatColor.BLACK, DyeColor.BLACK, "黑", "black");

    private final ChatColor chatColor;
    private final DyeColor dyeColor;
    private final String[] keywords;

    TeamColor(ChatColor chatColor, DyeColor dyeColor, String... keywords) {
        this.chatColor = chatColor;
        this.dyeColor = dyeColor;
        this.keywords = keywords;
    }

    public ChatColor getChatColor() {
        return chatColor;
    }

    public DyeColor getDyeColor() {
        return dyeColor;
    }

    public org.bukkit.Color getColor() {
        return dyeColor.getColor();
    }

    public static TeamColor fromApi(org.screamingsandals.bedwars.api.TeamColor color) {
        TeamColor mapped = fromApiOrNull(color);
        return mapped != null ? mapped : WHITE;
    }

    public static TeamColor fromApiOrNull(org.screamingsandals.bedwars.api.TeamColor color) {
        if (color == null) {
            return null;
        }
        try {
            return TeamColor.valueOf(color.name());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * 有些地图的队伍没有写 color（或被写成了插件不认识的值），
     * ScreamingBedwars 会返回 null 或者无法识别的颜色。
     * 这里再按队伍名（中英文）猜一次，避免整支队伍变成白色。
     */
    public static TeamColor fromName(String teamName) {
        if (teamName == null || teamName.isEmpty()) {
            return null;
        }
        String name = teamName.toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "").replace("队", "");
        TeamColor best = null;
        int bestLength = 0;
        for (TeamColor teamColor : values()) {
            for (String keyword : teamColor.keywords) {
                String key = keyword.replace("_", "");
                if (name.contains(key) && key.length() > bestLength) {
                    best = teamColor;
                    bestLength = key.length();
                }
            }
        }
        return best;
    }
}
