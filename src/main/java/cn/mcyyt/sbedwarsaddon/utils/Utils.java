package cn.mcyyt.sbedwarsaddon.utils;

import io.github.bedwarsrel.BedwarsRel;
import io.github.bedwarsrel.events.BedwarsResourceSpawnEvent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.lang.reflect.Method;

public class Utils {

    public static Location toLocation(String loc) {
        try {
            String[] ary = loc.split(", ");
            if (Bukkit.getWorld(ary[0]) != null) {
                Location location = new Location(Bukkit.getWorld(ary[0]), Double.parseDouble(ary[1]), Double.parseDouble(ary[2]), Double.parseDouble(ary[3]));
                if (ary.length > 4) {
                    location.setYaw(Float.parseFloat(ary[4]));
                    location.setPitch(Float.parseFloat(ary[5]));
                }
                return location;
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    public static void sendMessage(Player player, Player placeholderPlayer, String text) {
        player.sendMessage(PlaceholderAPIUtil.setPlaceholders(placeholderPlayer, text));
    }

    public static void sendPlayerActionbar(Player player, String text) {
        if (player == null || !player.isOnline()) {
            return;
        }
        text = PlaceholderAPIUtil.setPlaceholders(player, text);
        try {
            com.comphenix.protocol.ProtocolManager protocolManager =
                    com.comphenix.protocol.ProtocolLibrary.getProtocolManager();
            com.comphenix.protocol.events.PacketContainer packet =
                    protocolManager.createPacket(com.comphenix.protocol.PacketType.Play.Server.CHAT);
            packet.getChatTypes().write(0, com.comphenix.protocol.wrappers.EnumWrappers.ChatType.GAME_INFO);
            packet.getChatComponents().write(0,
                    com.comphenix.protocol.wrappers.WrappedChatComponent.fromText(text));
            protocolManager.sendServerPacket(player, packet);
        } catch (Throwable ignored) {
            try {
                player.sendMessage(text);
            } catch (Throwable ignored2) {
            }
        }
    }

    public static void sendTitle(Player player, Player PlaceholderPlayer, Double fadeIn, Double stay, Double fadeOut, String title, String subtitle) {
        if (title != null) {
            title = PlaceholderAPIUtil.setPlaceholders(PlaceholderPlayer, title);
        }
        if (subtitle != null) {
            subtitle = PlaceholderAPIUtil.setPlaceholders(PlaceholderPlayer, subtitle);
        }
        sendTitle(player, fadeIn, stay, fadeOut, title, subtitle);
    }

    public static void sendTitle(Player player, Double fadeIn, Double stay, Double fadeOut, String title, String subtitle) {
        if (player == null || !player.isOnline()) return;
        try {
            int fadeInTicks = (int) (fadeIn == null ? 10 : fadeIn * 20);
            int stayTicks = (int) (stay == null ? 40 : stay * 20);
            int fadeOutTicks = (int) (fadeOut == null ? 10 : fadeOut * 20);
            String finalTitle = title == null ? "" : ChatColor.translateAlternateColorCodes('&', title)
                    .replaceAll("%player%", player.getDisplayName());
            String finalSubtitle = subtitle == null ? "" : ChatColor.translateAlternateColorCodes('&', subtitle)
                    .replaceAll("%player%", player.getDisplayName());
            player.sendTitle(finalTitle, finalSubtitle, fadeInTicks, stayTicks, fadeOutTicks);
        } catch (Throwable ignored) {
        }
    }

    public static void clearTitle(Player player) {
        if (player == null || !player.isOnline()) return;
        try {
            player.resetTitle();
        } catch (Throwable ignored) {
        }
    }

    public static String getFormattedTimeLeft(int time) {
        int min = time / 60;
        int sec = time % 60;
        return String.format("%02d:%02d", min, sec);
    }

    public static String upperInitials(String str) {
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    public static String generateResourcePointKey(BedwarsResourceSpawnEvent event) {
        Location loc = event.getLocation();
        return String.format("%s_%s_%d_%d_%d",
                event.getGame().getName(),
                event.getResource().getType().toString(),
                loc.getBlockX(),
                loc.getBlockY(),
                loc.getBlockZ()
        );
    }

    public static boolean hasEffectOfType(PotionMeta potionMeta, ItemStack itemStack, PotionEffectType effectType) {
        // 检查自定义药水效果
        for (PotionEffect potionEffect : potionMeta.getCustomEffects()) {
            if (potionEffect.getType().equals(effectType)) {
                return true;
            }
        }

        // 检查基础药水类型
        try {
            org.bukkit.potion.Potion potion = org.bukkit.potion.Potion.fromItemStack(itemStack);
            PotionEffectType type = potion.getType().getEffectType();
            if (type != null && type.equals(effectType)) {
                return true;
            }
        } catch (Exception ex) {
            // 处理药水转换异常
        }

        return false;
    }
}


