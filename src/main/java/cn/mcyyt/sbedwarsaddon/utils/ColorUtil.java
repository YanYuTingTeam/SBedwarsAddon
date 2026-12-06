package cn.mcyyt.sbedwarsaddon.utils;

import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.List;

public class ColorUtil {

    public static String color(String s) {
        if (s == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public static List<String> colorList(List<String> list) {
        List<String> clist = new ArrayList<>();
        if (list == null) {
            return clist;
        }
        for (String l : list) {
            clist.add(color(l));
        }
        return clist;
    }

    public static String removeColor(String s) {
        if (s == null) {
            return "";
        }
        return ChatColor.stripColor(s);
    }

    public static List<String> removeListColor(List<String> list) {
        List<String> clist = new ArrayList<>();
        if (list == null) {
            return clist;
        }
        for (String l : list) {
            clist.add(removeColor(l));
        }
        return clist;
    }
}
