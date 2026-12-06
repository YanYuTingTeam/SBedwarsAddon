package io.github.bedwarsrel.utils;

import org.bukkit.Sound;

public class SoundMachine {

    public static Sound get(String... names) {
        for (String name : names) {
            try {
                Sound sound = Sound.valueOf(name);
                if (sound != null) {
                    return sound;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static void playSound(org.bukkit.entity.Player player, String soundName, float volume, float pitch) {
        Sound sound = get(soundName);
        if (sound != null && player != null) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }
}
