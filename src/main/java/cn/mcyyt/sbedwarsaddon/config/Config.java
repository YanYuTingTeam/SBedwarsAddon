package cn.mcyyt.sbedwarsaddon.config;

import io.github.bedwarsrel.BedwarsRel;
import cn.mcyyt.sbedwarsaddon.Main;
import cn.mcyyt.sbedwarsaddon.utils.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.map.MapView.Scale;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;

public class Config {

    public static boolean hide_player;
    public static boolean tab_health;
    public static boolean tag_health;
    public static boolean item_merge;
    public static boolean hunger_change;
    public static boolean clear_bottle;
    public static boolean do_not_drink_randomevent_same_effect;
    public static boolean fast_respawn;
    public static boolean disable_advancements;
    public static boolean balance_teams;
    public static boolean disable_collision;
    public static boolean void_instant_death;
    public static double void_instant_death_y;
    public static boolean motd_enabled;
    public static String motd_waiting;
    public static String motd_last_room_waiting;
    public static String motd_last_room_full;
    public static String motd_all_full;
    public static String motd_no_game;
    public static boolean statistics_enabled;
    public static String statistics_type;
    public static boolean statistics_show_on_game_end;
    public static int statistics_score_kill;
    public static int statistics_score_final_kill;
    public static int statistics_score_bed_destroy;
    public static int statistics_score_win;
    public static int statistics_score_lose;
    public static int statistics_score_die;
    public static String statistics_mysql_host;
    public static int statistics_mysql_port;
    public static String statistics_mysql_database;
    public static String statistics_mysql_username;
    public static String statistics_mysql_password;
    public static String statistics_mysql_table;
    public static boolean statistics_mysql_use_ssl;
    public static String date_format;
    public static boolean chat_format_enabled;
    public static boolean chat_format_chat_lobby;
    public static boolean chat_format_chat_all;
    public static boolean chat_format_chat_spectator;
    public static String chat_format_lobby;
    public static String chat_format_lobby_team;
    public static List<String> chat_format_all_prefix;
    public static String chat_format_ingame;
    public static String chat_format_ingame_all;
    public static String chat_format_spectator;
    public static int kill_vaild;
    public static boolean killed_chat_enabled;
    public static String killed_chat_message;
    public static String killed_chat_death;
    public static String killed_chat_final;
    public static boolean quit_chat_enabled;
    public static String quit_chat_message;
    public static boolean bedbreak_chat_enabled;
    public static String bedbreak_chat_message;
    public static List<String> timecommand_startcommand;
    public static boolean select_team_enabled;
    public static String select_team_status_select;
    public static String select_team_status_inteam;
    public static String select_team_status_team_full;
    public static String select_team_no_players;
    public static String select_team_item_name;
    public static List<String> select_team_item_lore;
    public static boolean lobby_block_enabled;
    public static int lobby_block_position_1_x;
    public static int lobby_block_position_1_y;
    public static int lobby_block_position_1_z;
    public static int lobby_block_position_2_x;
    public static int lobby_block_position_2_y;
    public static int lobby_block_position_2_z;
    public static boolean rejoin_enabled;
    public static String rejoin_message_rejoin;
    public static String rejoin_message_error;
    public static boolean bowdamage_enabled;
    public static String bowdamage_title;
    public static String bowdamage_subtitle;
    public static String bowdamage_message;
    public static boolean damagetitle_enabled;
    public static String damagetitle_title;
    public static String damagetitle_subtitle;
    public static boolean jointitle_enabled;
    public static String jointitle_title;
    public static String jointitle_subtitle;
    public static boolean jointitle_broadcast;
    public static String jointitle_status_waiting;
    public static String jointitle_status_starting;
    public static boolean moreplayer_title_enabled;
    public static String moreplayer_title;
    public static String moreplayer_title_subtitle;
    public static boolean die_out_title_enabled;
    public static String die_out_title_title;
    public static String die_out_title_subtitle;
    public static boolean destroyed_title_enabled;
    public static String destroyed_title_title;
    public static String destroyed_title_subtitle;
    public static String destroyed_other_title;
    public static String destroyed_other_subtitle;
    public static String destroyed_destroyer_title;
    public static String destroyed_destroyer_subtitle;
    public static boolean start_title_enabled;
    public static List<String> start_title_title;
    public static String start_title_subtitle;
    public static boolean victory_title_enabled;
    public static List<String> victory_title_title;
    public static String victory_title_subtitle;
    public static boolean play_sound_enabled;
    public static List<String> play_sound_sound_start;
    public static List<String> play_sound_sound_death;
    public static List<String> play_sound_sound_kill;
    public static List<String> play_sound_sound_upgrade;
    public static List<String> play_sound_sound_no_resource;
    public static List<String> play_sound_sound_sethealth;
    public static List<String> play_sound_sound_enable_witherbow;
    public static List<String> play_sound_sound_witherbow;
    public static List<String> play_sound_sound_deathmode;
    public static List<String> play_sound_sound_over;
    public static boolean compass_enabled;
    public static String compass_item_name;
    public static String compass_back;
    public static List<String> compass_item_lore;
    public static List<String> compass_lore_send_message;
    public static List<String> compass_lore_select_team;
    public static List<String> compass_lore_select_resources;
    public static List<String> compass_resources;
    public static Map<String, String> compass_resources_name;
    public static String compass_gui_title;
    public static String compass_item_III_II;
    public static String compass_item_IV_II;
    public static String compass_item_V_II;
    public static String compass_item_VI_II;
    public static String compass_item_VII_II;
    public static String compass_item_VIII_II;
    public static String compass_item_III_III;
    public static String compass_item_IV_III;
    public static String compass_item_V_III;
    public static String compass_item_VI_III;
    public static String compass_item_VII_III;
    public static String compass_message_III_II;
    public static String compass_message_IV_II;
    public static String compass_message_V_II;
    public static String compass_message_VI_II;
    public static String compass_message_VII_II;
    public static String compass_message_VIII_II;
    public static String compass_message_III_III;
    public static String compass_message_IV_III;
    public static String compass_message_V_III;
    public static String compass_message_VI_III;
    public static String compass_message_VII_III;
    public static boolean graffiti_enabled;
    public static boolean graffiti_holographic_enabled;
    public static String graffiti_holographic_text;
    public static boolean shop_enabled;
    public static boolean shop_enabled_addonopen;
    public static List<String> shop_item_shop_name;
    public static boolean respawn_enabled;
    public static double respawn_centre_height;
    public static boolean respawn_protected_enabled;
    public static int respawn_protected_time;
    public static String respawn_respawn_message_respawn;
    public static String respawn_respawn_message_attack_protected;
    public static String respawn_respawn_message_has_protected;
    public static int respawn_respawn_delay;
    public static String respawn_countdown_title;
    public static String respawn_countdown_subtitle;
    public static String respawn_countdown_message;
    public static String respawn_respawn_title;
    public static String respawn_respawn_subtitle;
    public static String respawn_respawn_message;
    public static boolean giveitem_keeparmor;
    public static String giveitem_deny_move_message;
    public static Map<String, Object> giveitem_armor_helmet_item;
    public static Map<String, Object> giveitem_armor_chestplate_item;
    public static Map<String, Object> giveitem_armor_leggings_item;
    public static Map<String, Object> giveitem_armor_boots_item;
    public static String giveitem_armor_helmet_give;
    public static String giveitem_armor_chestplate_give;
    public static String giveitem_armor_leggings_give;
    public static String giveitem_armor_boots_give;
    public static boolean giveitem_armor_helmet_move;
    public static boolean giveitem_armor_chestplate_move;
    public static boolean giveitem_armor_leggings_move;
    public static boolean giveitem_armor_boots_move;
    public static boolean sethealth_start_enabled;
    public static int sethealth_start_health;
    public static boolean resource_no_drop_on_first_spawn;
    public static boolean resource_gensplit_enabled;
    public static double resource_gensplit_range;
    public static List<String> resource_gensplit_items;
    public static boolean resourcelimit_enabled;
    public static List<String[]> resourcelimit_limit;
    public static boolean game_chest_enabled;
    public static boolean game_chest_auto_create_team_chest_enabled;
    public static boolean game_chest_auto_create_team_chest_respawning_open;
    public static int game_chest_range;
    public static String game_chest_message;
    public static boolean invisibility_player_enabled;
    public static boolean invisibility_player_footstep;
    public static boolean invisibility_player_hide_particles;
    public static boolean invisibility_player_damage_show_player;
    public static boolean witherbow_enabled;
    public static int witherbow_gametime;
    public static boolean witherbow_tips_on_start;
    public static List<Integer> witherbow_remind_times;
    public static String witherbow_countdown_message;
    public static String witherbow_already_start;
    public static String witherbow_title;
    public static String witherbow_subtitle;
    public static String witherbow_message;
    public static boolean deathmode_enabled;
    public static int deathmode_gametime;
    public static String deathmode_title;
    public static String deathmode_subtitle;
    public static String deathmode_message;
    public static boolean deathmode_border_enabled;
    public static int deathmode_border_seconds;
    public static double deathmode_border_size;
    public static double deathmode_border_damage;
    public static int deathmode_border_warningdistance;
    public static boolean deathmode_explosion_effect;
    public static boolean deathitem_enabled;
    public static List<String> deathitem_items;
    public static boolean deathitem_item_name_chinesize;
    public static String deathitem_message;
    public static boolean nobreakbed_enabled;
    public static int nobreakbed_gametime;
    public static String nobreakbed_nobreakmessage;
    public static String nobreakbed_title;
    public static String nobreakbed_subtitle;
    public static String nobreakbed_message;
    public static boolean spawn_no_build_spawn_enabled;
    public static int spawn_no_build_spawn_range;
    public static boolean spawn_no_build_resource_enabled;
    public static int spawn_no_build_resource_range;
    public static String spawn_no_build_message;
    public static boolean holographic_resource_enabled;
    public static boolean holographic_bed_title_bed_alive_enabled;
    public static boolean holographic_bed_title_bed_destroyed_enabled;
    public static double holographic_resource_speed;
    public static List<String> holographic_resource;
    public static String holographic_bedtitle_bed_alive_title;
    public static String holographic_bedtitle_bed_destroyed_title;
    public static boolean killsoul_enabled;
    public static boolean killsoul_autodetect;
    public static int killsoul_onkillstreak;
    public static boolean killsoul_no_drop;
    public static String killsoul_item_material;
    public static String killsoul_item_name;
    public static List<String> killsoul_item_lore;
    public static boolean killstreak_fix_display_count;
    public static boolean killstreak_title_autodetect;
    public static boolean killstreak_title_enabled;
    public static String killstreak_title_text;
    public static boolean killstreak_message_enabled;
    public static boolean killstreak_message_send_killer_empty_message;
    public static Map<Integer, String> killstreak_message_broadcasts;
    public static boolean pearlnodamage_autodetect;
    public static boolean pearlnodamage_enabled;
    public static boolean overstats_enabled;
    public static boolean overstats_title_enabled;
    public static boolean overstats_title_fix_kda;
    public static List<String> overstats_message;
    public static boolean actionbar_enabled;
    public static String actionbar_normal;
    public static String actionbar_witherbow;
    public static boolean friendlybreak_kick_enabled;
    public static int friendlybreak_kick_max_breaks;
    public static String friendlybreak_message_warning;
    public static String friendlybreak_message_kick;
    public static String friendlybreak_message_broadcast;
    public static boolean anti_gap_breakbed_enabled;
    public static int anti_gap_breakbed_distance;
    public static String anti_gap_breakbed_message;
    public static List<String> planinfo;
    public static String playertag_prefix;
    public static String playertag_suffix;
    public static String playerlist_prefix;
    public static String playerlist_suffix;
    public static int scoreboard_interval;
    public static List<String> scoreboard_title;
    public static String scoreboard_you;
    public static String scoreboard_plan_time;
    public static String scoreboard_plan_name;
    public static String scoreboard_team_bed_status_bed_alive;
    public static String scoreboard_team_bed_status_bed_alive_empty;
    public static String scoreboard_team_bed_status_bed_destroyed;
    public static String scoreboard_team_status_format_bed_alive;
    public static String scoreboard_team_status_format_bed_alive_empty;
    public static String scoreboard_team_status_format_bed_destroyed;
    public static String scoreboard_team_status_format_team_dead;
    public static Map<String, List<String>> scoreboard_lines;
    /** 指定队伍的整行覆盖: scoreboard.team_lines.<队伍名> = "格式", 优先于 team_status_format */
    public static Map<String, String> scoreboard_team_lines;
    public static boolean lobby_scoreboard_enabled;
    public static int lobby_scoreboard_interval;
    public static String lobby_scoreboard_state_waiting_moreplayers;
    public static String lobby_scoreboard_state_waiting_moreteams;
    public static String lobby_scoreboard_state_countdown;
    public static List<String> lobby_scoreboard_title;
    public static List<String> lobby_scoreboard_lines;
    public static Map<String, List<String>> game_shop_item;
    public static Map<String, String> game_shop_shops;
    public static List<MapView> image_maps;
    public static boolean isBedwarsXPEnabled = false;
    public static String bwrelPrefix;
    public static boolean hasKeptInventory;
    private static FileConfiguration file_config;
    private static FileConfiguration language_config;

    private static FileConfiguration getVerifiedConfig(String fileName) {
        Map<String, String> configVersion = new HashMap<>();
        configVersion.put("config.yml", "25");
        configVersion.put("language.yml", "5");
        File file = new File(Main.getInstance().getDataFolder(), "/" + fileName);
        if (!file.exists()) {
            Main.getInstance().getLocaleConfig().saveResource(fileName);
            return YamlConfiguration.loadConfiguration(file);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        if (!config.contains("version") || !config.getString("version").equals(configVersion.getOrDefault(fileName, ""))) {
            file.renameTo(new File(Main.getInstance().getDataFolder(), "/" + fileName.split("\\.")[0] + "_" + new SimpleDateFormat("yyyy_MM_dd_HH_mm_ss").format(new Date()) + "_old.yml"));
            Main.getInstance().getLocaleConfig().saveResource(fileName);
            config = YamlConfiguration.loadConfiguration(file);
        }
        return config;
    }

    public static void loadConfig() {
        Main.getInstance().getEditHolographicManager().removeAll();
        String prefix = "[" + Main.getInstance().getDescription().getName() + "] ";
        Bukkit.getConsoleSender().sendMessage(prefix + Main.getInstance().getLocaleConfig().getLanguage("loading_config"));
        File folder = new File(Main.getInstance().getDataFolder(), "/");
        if (!folder.exists()) {
            folder.mkdirs();
        }
        Main.getInstance().getLocaleConfig().loadLocaleConfig();
        file_config = getVerifiedConfig("config.yml");
        language_config = getVerifiedConfig("language.yml");
        Bukkit.getConsoleSender().sendMessage(prefix + Main.getInstance().getLocaleConfig().getLanguage("saved_config"));
        Main.getInstance().reloadConfig();
        FileConfiguration config = Main.getInstance().getConfig();
        hide_player = config.getBoolean("hide_player");
        tab_health = config.getBoolean("tab_health");
        tag_health = config.getBoolean("tag_health");
        item_merge = config.getBoolean("item_merge");
        hunger_change = config.getBoolean("hunger_change");
        clear_bottle = config.getBoolean("clear_bottle");
        do_not_drink_randomevent_same_effect = config.getBoolean("do_not_drink_randomevent_same_effect");
        fast_respawn = config.getBoolean("fast_respawn");
        disable_advancements = config.getBoolean("disable_advancements", true);
        balance_teams = config.getBoolean("balance_teams", true);
        disable_collision = config.getBoolean("disable_collision", true);
        void_instant_death = config.getBoolean("void_instant_death.enabled", true);
        void_instant_death_y = config.getDouble("void_instant_death.y", 0.0D);
        motd_enabled = config.getBoolean("motd.enabled", false);
        motd_waiting = ColorUtil.color(config.getString("motd.waiting", "&a等待加入 &7({available}/{total})"));
        motd_last_room_waiting = ColorUtil.color(config.getString("motd.last_room_waiting", "&e仅剩最后1个房间可加入"));
        motd_last_room_full = ColorUtil.color(config.getString("motd.last_room_full", "&6仅剩最后1个房间已满"));
        motd_all_full = ColorUtil.color(config.getString("motd.all_full", "&c所有房间已满"));
        motd_no_game = ColorUtil.color(config.getString("motd.no_game", "&c无可用房间"));
        statistics_enabled = config.getBoolean("statistics.enabled", true);
        statistics_type = config.getString("statistics.type", "yaml");
        statistics_show_on_game_end = config.getBoolean("statistics.show-on-game-end", true);
        statistics_score_kill = config.getInt("statistics.scores.kill", 10);
        statistics_score_final_kill = config.getInt("statistics.scores.final-kill", 20);
        statistics_score_bed_destroy = config.getInt("statistics.scores.bed-destroy", 25);
        statistics_score_win = config.getInt("statistics.scores.win", 50);
        statistics_score_lose = config.getInt("statistics.scores.lose", 0);
        statistics_score_die = config.getInt("statistics.scores.die", 0);
        statistics_mysql_host = config.getString("statistics.mysql.host", "127.0.0.1");
        statistics_mysql_port = config.getInt("statistics.mysql.port", 3306);
        statistics_mysql_database = config.getString("statistics.mysql.database", "bedwars");
        statistics_mysql_username = config.getString("statistics.mysql.username", "root");
        statistics_mysql_password = config.getString("statistics.mysql.password", "password");
        statistics_mysql_table = config.getString("statistics.mysql.table", "sbw_stats_players");
        statistics_mysql_use_ssl = config.getBoolean("statistics.mysql.use-ssl", false);
        date_format = config.getString("date_format");
        chat_format_enabled = config.getBoolean("chat_format.enabled");
        chat_format_chat_lobby = config.getBoolean("chat_format.chat.lobby");
        chat_format_chat_all = config.getBoolean("chat_format.chat.all");
        chat_format_chat_spectator = config.getBoolean("chat_format.chat.spectator");
        chat_format_all_prefix = config.getStringList("chat_format.all_prefix");
        chat_format_lobby = ColorUtil.color(config.getString("chat_format.lobby"));
        chat_format_lobby_team = ColorUtil.color(config.getString("chat_format.lobby_team"));
        chat_format_ingame = ColorUtil.color(config.getString("chat_format.ingame"));
        chat_format_ingame_all = ColorUtil.color(config.getString("chat_format.ingame_all"));
        chat_format_spectator = ColorUtil.color(config.getString("chat_format.spectator"));
        kill_vaild = Math.max(0, config.getInt("kill_vaild", 600));
        killed_chat_enabled = config.getBoolean("killed_chat.enabled");
        killed_chat_message = ColorUtil.color(config.getString("killed_chat.message"));
        killed_chat_final = ColorUtil.color(config.getString("killed_chat.final"));
        killed_chat_death = ColorUtil.color(config.getString("killed_chat.death"));
        bedbreak_chat_enabled = config.getBoolean("bedbreak_chat.enabled");
        bedbreak_chat_message = ColorUtil.color(config.getString("bedbreak_chat.message"));
        quit_chat_enabled = config.getBoolean("quit_chat.enabled");
        quit_chat_message = ColorUtil.color(config.getString("quit_chat.message"));
        timecommand_startcommand = ColorUtil.colorList(config.getStringList("timecommand.startcommand"));
        giveitem_keeparmor = config.getBoolean("giveitem.keeparmor");
        giveitem_deny_move_message = config.getString("giveitem.deny_move_message");
        giveitem_armor_helmet_item = firstMap(config, "giveitem.armor.helmet.item");
        giveitem_armor_chestplate_item = firstMap(config, "giveitem.armor.chestplate.item");
        giveitem_armor_leggings_item = firstMap(config, "giveitem.armor.leggings.item");
        giveitem_armor_boots_item = firstMap(config, "giveitem.armor.boots.item");
        giveitem_armor_helmet_give = config.getString("giveitem.armor.helmet.give");
        giveitem_armor_chestplate_give = config.getString("giveitem.armor.chestplate.give");
        giveitem_armor_leggings_give = config.getString("giveitem.armor.leggings.give");
        giveitem_armor_boots_give = config.getString("giveitem.armor.boots.give");
        giveitem_armor_helmet_move = config.getBoolean("giveitem.armor.helmet.move");
        giveitem_armor_chestplate_move = config.getBoolean("giveitem.armor.chestplate.move");
        giveitem_armor_leggings_move = config.getBoolean("giveitem.armor.leggings.move");
        giveitem_armor_boots_move = config.getBoolean("giveitem.armor.boots.move");
        select_team_enabled = config.getBoolean("select_team.enabled");
        select_team_status_select = ColorUtil.color(config.getString("select_team.status.select"));
        select_team_status_inteam = ColorUtil.color(config.getString("select_team.status.inteam"));
        select_team_status_team_full = ColorUtil.color(config.getString("select_team.status.team_full"));
        select_team_no_players = ColorUtil.color(config.getString("select_team.no_players"));
        select_team_item_name = ColorUtil.color(config.getString("select_team.item.name"));
        select_team_item_lore = ColorUtil.colorList(config.getStringList("select_team.item.lore"));
        lobby_block_enabled = config.getBoolean("lobby_block.enabled");
        lobby_block_position_1_x = config.getInt("lobby_block.position_1.x");
        lobby_block_position_1_y = config.getInt("lobby_block.position_1.y");
        lobby_block_position_1_z = config.getInt("lobby_block.position_1.z");
        lobby_block_position_2_x = config.getInt("lobby_block.position_2.x");
        lobby_block_position_2_y = config.getInt("lobby_block.position_2.y");
        lobby_block_position_2_z = config.getInt("lobby_block.position_2.z");
        rejoin_enabled = config.getBoolean("rejoin.enabled");
        rejoin_message_rejoin = ColorUtil.color(config.getString("rejoin.message.rejoin"));
        rejoin_message_error = ColorUtil.color(config.getString("rejoin.message.error"));
        bowdamage_enabled = config.getBoolean("bowdamage.enabled");
        bowdamage_title = ColorUtil.color(config.getString("bowdamage.title"));
        bowdamage_subtitle = ColorUtil.color(config.getString("bowdamage.subtitle"));
        bowdamage_message = ColorUtil.color(config.getString("bowdamage.message"));
        damagetitle_enabled = config.getBoolean("damagetitle.enabled");
        damagetitle_title = ColorUtil.color(config.getString("damagetitle.title"));
        damagetitle_subtitle = ColorUtil.color(config.getString("damagetitle.subtitle"));
        jointitle_enabled = config.getBoolean("jointitle.enabled");
        jointitle_title = config.getString("jointitle.title");
        jointitle_subtitle = config.getString("jointitle.subtitle");
        jointitle_broadcast = config.getBoolean("jointitle.broadcast");
        jointitle_status_waiting = config.getString("jointitle.status.waiting");
        jointitle_status_starting = config.getString("jointitle.status.starting");
        moreplayer_title_enabled = config.getBoolean("moreplayer_title.enabled");
        moreplayer_title = config.getString("moreplayer_title.title");
        moreplayer_title_subtitle = config.getString("moreplayer_title.subtitle");
        die_out_title_enabled = config.getBoolean("die_out_title.enabled");
        die_out_title_title = ColorUtil.color(config.getString("die_out_title.title"));
        die_out_title_subtitle = ColorUtil.color(config.getString("die_out_title.subtitle"));
        destroyed_title_enabled = config.getBoolean("destroyed_title.enabled");
        destroyed_title_title = ColorUtil.color(config.getString("destroyed_title.title"));
        destroyed_title_subtitle = ColorUtil.color(config.getString("destroyed_title.subtitle"));
        destroyed_other_title = ColorUtil.color(config.getString("destroyed_title.other_team.title"));
        destroyed_other_subtitle = ColorUtil.color(config.getString("destroyed_title.other_team.subtitle"));
        destroyed_destroyer_title = ColorUtil.color(config.getString("destroyed_title.destroyer.title"));
        destroyed_destroyer_subtitle = ColorUtil.color(config.getString("destroyed_title.destroyer.subtitle"));
        start_title_enabled = config.getBoolean("start_title.enabled");
        start_title_title = ColorUtil.colorList(config.getStringList("start_title.title"));
        start_title_subtitle = ColorUtil.color(config.getString("start_title.subtitle"));
        victory_title_enabled = config.getBoolean("victory_title.enabled");
        victory_title_title = ColorUtil.colorList(config.getStringList("victory_title.title"));
        victory_title_subtitle = ColorUtil.color(config.getString("victory_title.subtitle"));
        play_sound_enabled = config.getBoolean("play_sound.enabled");
        play_sound_sound_start = config.getStringList("play_sound.sound.start");
        play_sound_sound_death = config.getStringList("play_sound.sound.death");
        play_sound_sound_kill = config.getStringList("play_sound.sound.kill");
        play_sound_sound_no_resource = config.getStringList("play_sound.sound.no_resource");
        play_sound_sound_upgrade = config.getStringList("play_sound.sound.upgrade");
        play_sound_sound_sethealth = config.getStringList("play_sound.sound.sethealth");
        play_sound_sound_enable_witherbow = config.getStringList("play_sound.sound.enable_witherbow");
        play_sound_sound_witherbow = config.getStringList("play_sound.sound.witherbow");
        play_sound_sound_deathmode = config.getStringList("play_sound.sound.deathmode");
        play_sound_sound_over = config.getStringList("play_sound.sound.over");
        compass_enabled = config.getBoolean("compass.enabled");
        compass_item_name = ColorUtil.color(config.getString("compass.item_name"));
        compass_item_lore = ColorUtil.colorList(config.getStringList("compass.item_lore"));
        compass_lore_send_message = ColorUtil.colorList(config.getStringList("compass.lore.send_message"));
        compass_lore_select_team = ColorUtil.colorList(config.getStringList("compass.lore.select_team"));
        compass_lore_select_resources = ColorUtil.colorList(config.getStringList("compass.lore.select_resources"));
        compass_resources_name = new HashMap<>();
        compass_resources = new ArrayList<>();
        for (String type : sectionKeys(config.getConfigurationSection("compass.resources"))) {
            compass_resources_name.put(type, ColorUtil.color(config.getString("compass.resources." + type)));
            compass_resources.add(type);
        }
        compass_back = ColorUtil.color(config.getString("compass.back"));
        compass_gui_title = ColorUtil.color(config.getString("compass.gui_title")) + "§c§g";
        compass_item_III_II = ColorUtil.color(config.getString("compass.item.III_II"));
        compass_item_IV_II = ColorUtil.color(config.getString("compass.item.IV_II"));
        compass_item_V_II = ColorUtil.color(config.getString("compass.item.V_II"));
        compass_item_VI_II = ColorUtil.color(config.getString("compass.item.VI_II"));
        compass_item_VII_II = ColorUtil.color(config.getString("compass.item.VII_II"));
        compass_item_VIII_II = ColorUtil.color(config.getString("compass.item.VIII_II"));
        compass_item_III_III = ColorUtil.color(config.getString("compass.item.III_III"));
        compass_item_IV_III = ColorUtil.color(config.getString("compass.item.IV_III"));
        compass_item_V_III = ColorUtil.color(config.getString("compass.item.V_III"));
        compass_item_VI_III = ColorUtil.color(config.getString("compass.item.VI_III"));
        compass_item_VII_III = ColorUtil.color(config.getString("compass.item.VII_III"));
        compass_message_III_II = ColorUtil.color(config.getString("compass.message.III_II"));
        compass_message_IV_II = ColorUtil.color(config.getString("compass.message.IV_II"));
        compass_message_V_II = ColorUtil.color(config.getString("compass.message.V_II"));
        compass_message_VI_II = ColorUtil.color(config.getString("compass.message.VI_II"));
        compass_message_VII_II = ColorUtil.color(config.getString("compass.message.VII_II"));
        compass_message_VIII_II = ColorUtil.color(config.getString("compass.message.VIII_II"));
        compass_message_III_III = ColorUtil.color(config.getString("compass.message.III_III"));
        compass_message_IV_III = ColorUtil.color(config.getString("compass.message.IV_III"));
        compass_message_V_III = ColorUtil.color(config.getString("compass.message.V_III"));
        compass_message_VI_III = ColorUtil.color(config.getString("compass.message.VI_III"));
        compass_message_VII_III = ColorUtil.color(config.getString("compass.message.VII_III"));
        graffiti_enabled = config.getBoolean("graffiti.enabled");
        graffiti_holographic_enabled = config.getBoolean("graffiti.holographic.enabled");
        graffiti_holographic_text = ColorUtil.color(config.getString("graffiti.holographic.text"));
        shop_enabled = config.getBoolean("shop.enabled");
        shop_enabled_addonopen = config.getBoolean("shop.enabled_addonopen");
        shop_item_shop_name = ColorUtil.colorList(config.getStringList("shop.item_shop.name"));
        respawn_enabled = config.getBoolean("respawn.enabled");
        respawn_centre_height = config.getDouble("respawn.centre.height");
        respawn_protected_enabled = config.getBoolean("respawn.protected.enabled");
        respawn_protected_time = config.getInt("respawn.protected.time");
        respawn_respawn_message_respawn = config.getString("respawn.protected.message.respawn");
        respawn_respawn_message_attack_protected = config.getString("respawn.protected.message.attack_protected");
        respawn_respawn_message_has_protected = config.getString("respawn.protected.message.has_protected");
        respawn_respawn_delay = config.getInt("respawn.respawn_delay");
        respawn_countdown_title = ColorUtil.color(config.getString("respawn.countdown.title"));
        respawn_countdown_subtitle = ColorUtil.color(config.getString("respawn.countdown.subtitle"));
        respawn_countdown_message = ColorUtil.color(config.getString("respawn.countdown.message"));
        respawn_respawn_title = ColorUtil.color(config.getString("respawn.respawn.title"));
        respawn_respawn_subtitle = ColorUtil.color(config.getString("respawn.respawn.subtitle"));
        respawn_respawn_message = ColorUtil.color(config.getString("respawn.respawn.message"));
        sethealth_start_enabled = config.getBoolean("sethealth.start.enabled");
        sethealth_start_health = config.getInt("sethealth.start.health");
        resource_no_drop_on_first_spawn = config.getBoolean("resource.no_drop_on_first_spawn");
        resource_gensplit_enabled = config.getBoolean("resource.gensplit.enabled");
        resource_gensplit_range = config.getDouble("resource.gensplit.range");
        resource_gensplit_items = config.getStringList("resource.gensplit.items");
        deathitem_items = config.getStringList("deathitem.items");
        resourcelimit_enabled = config.getBoolean("resource.limit.enabled");
        resourcelimit_limit = new ArrayList<>();
        for (String w : config.getStringList("resourcelimit.limit.limit")) {
            String[] ary = w.split(",");
            resourcelimit_limit.add(ary);
        }
        game_chest_enabled = config.getBoolean("game_chest.enabled");
        game_chest_auto_create_team_chest_enabled = config.getBoolean("game_chest.auto_create_team_chest.enabled");
        game_chest_auto_create_team_chest_respawning_open = config.getBoolean("game_chest.auto_create_team_chest.respawning_open");
        game_chest_range = config.getInt("game_chest.range");
        game_chest_message = ColorUtil.color(config.getString("game_chest.message"));
        invisibility_player_enabled = config.getBoolean("invisibility_player.enabled");
        invisibility_player_footstep = config.getBoolean("invisibility_player.footstep");
        invisibility_player_hide_particles = config.getBoolean("invisibility_player.hide_particles");
        invisibility_player_damage_show_player = config.getBoolean("invisibility_player.damage_show_player");
        witherbow_enabled = config.getBoolean("witherbow.enabled");
        witherbow_gametime = config.getInt("witherbow.gametime");
        witherbow_tips_on_start = config.getBoolean("witherbow.tips_on_start");
        witherbow_remind_times = config.getIntegerList("witherbow.remind_times");
        witherbow_countdown_message = config.getString("witherbow.countdown_message");
        witherbow_already_start = ColorUtil.color(config.getString("witherbow.already_start"));
        witherbow_title = ColorUtil.color(config.getString("witherbow.title"));
        witherbow_subtitle = ColorUtil.color(config.getString("witherbow.subtitle"));
        witherbow_message = ColorUtil.color(config.getString("witherbow.message"));
        deathmode_enabled = config.getBoolean("deathmode.enabled");
        deathmode_gametime = config.getInt("deathmode.gametime");
        deathmode_title = ColorUtil.color(config.getString("deathmode.title"));
        deathmode_subtitle = ColorUtil.color(config.getString("deathmode.subtitle"));
        deathmode_message = ColorUtil.color(config.getString("deathmode.message"));
        deathmode_border_enabled = config.getBoolean("deathmode.border.enabled");
        deathmode_border_seconds = config.getInt("deathmode.border.seconds");
        deathmode_border_size = config.getDouble("deathmode.border.size");
        deathmode_border_damage = config.getDouble("deathmode.border.damage");
        deathmode_border_warningdistance = config.getInt("deathmode.border.warningdistance");
        deathmode_explosion_effect = config.getBoolean("deathmode.explosion_effect");
        deathitem_enabled = config.getBoolean("deathitem.enabled");
        deathitem_items = config.getStringList("deathitem.items");
        deathitem_item_name_chinesize = config.getBoolean("deathitem.item_name_chinesize");
        deathitem_message = ColorUtil.color(config.getString("deathitem.message"));
        nobreakbed_nobreakmessage = ColorUtil.color(config.getString("nobreakbed.nobreakmessage"));
        nobreakbed_enabled = config.getBoolean("nobreakbed.enabled");
        nobreakbed_gametime = config.getInt("nobreakbed.gametime");
        nobreakbed_title = ColorUtil.color(config.getString("nobreakbed.title"));
        nobreakbed_subtitle = ColorUtil.color(config.getString("nobreakbed.subtitle"));
        nobreakbed_message = ColorUtil.color(config.getString("nobreakbed.message"));
        spawn_no_build_spawn_enabled = config.getBoolean("spawn_no_build.spawn.enabled");
        spawn_no_build_spawn_range = config.getInt("spawn_no_build.spawn.range");
        spawn_no_build_resource_enabled = config.getBoolean("spawn_no_build.resource.enabled");
        spawn_no_build_resource_range = config.getInt("spawn_no_build.resource.range");
        spawn_no_build_message = ColorUtil.color(config.getString("spawn_no_build.message"));
        holographic_resource_enabled = config.getBoolean("holographic.resource.enabled");
        holographic_bed_title_bed_alive_enabled = config.getBoolean("holographic.bed_title.bed_alive.enabled");
        holographic_bed_title_bed_destroyed_enabled = config.getBoolean("holographic.bed_title.bed_destroyed.enabled");
        killsoul_enabled = config.getBoolean("killsoul.enabled");
        killsoul_autodetect = config.getBoolean("killsoul.autodetect");
        killsoul_onkillstreak = config.getInt("killsoul.onkillstreak");
        killsoul_no_drop = config.getBoolean("killsoul.no_drop");
        killsoul_item_material = config.getString("killsoul.item.material");
        killsoul_item_name = ColorUtil.color(config.getString("killsoul.item.name"));
        killsoul_item_lore = ColorUtil.colorList(config.getStringList("killsoul.item.lore"));
        killstreak_fix_display_count = config.getBoolean("killstreak.fix_display_count");
        killstreak_title_autodetect = config.getBoolean("killstreak.title.autodetect");
        killstreak_title_enabled = config.getBoolean("killstreak.title.enabled");
        killstreak_title_text = config.getString("killstreak.title.text");
        killstreak_message_enabled = config.getBoolean("killstreak.message.enabled");
        killstreak_message_send_killer_empty_message = config.getBoolean("killstreak.message.send_killer_empty_message");
        killstreak_message_broadcasts = new HashMap<>();
        ConfigurationSection broadcastSection = config.getConfigurationSection("killstreak.message.broadcast");
        if (broadcastSection != null) {
            Set<String> keys = broadcastSection.getKeys(false);
            for (String key : keys) {
                try {
                    int killCount = Integer.parseInt(key);
                    String message = broadcastSection.getString(key);
                    if (message != null && !message.isEmpty()) {
                        killstreak_message_broadcasts.put(killCount, message);
                    }
                } catch (NumberFormatException e) {
                    Bukkit.getLogger().warning("无效的连杀数: " + key);
                }
            }
        }
        pearlnodamage_autodetect = config.getBoolean("pearlnodamage.autodetect");
        pearlnodamage_enabled = config.getBoolean("pearlnodamage.enabled");
        holographic_bed_title_bed_alive_enabled = config.getBoolean("holographic.bed_title.bed_alive.enabled");
        holographic_bed_title_bed_destroyed_enabled = config.getBoolean("holographic.bed_title.bed_destroyed.enabled");
        holographic_resource_speed = config.getDouble("holographic.resource.speed");
        holographic_resource = new ArrayList<>(sectionKeys(config.getConfigurationSection("holographic.resource.resources")));
        holographic_bedtitle_bed_destroyed_title = ColorUtil.color(config.getString("holographic.bed_title.bed_destroyed.title"));
        holographic_bedtitle_bed_alive_title = ColorUtil.color(config.getString("holographic.bed_title.bed_alive.title"));
        overstats_enabled = config.getBoolean("overstats.enabled");
        overstats_title_enabled = config.getBoolean("overstats.title.enabled");
        overstats_title_fix_kda = config.getBoolean("overstats.title.fix_kda");
        overstats_message = ColorUtil.colorList(config.getStringList("overstats.message"));
        actionbar_enabled = config.getBoolean("actionbar.enabled");
        actionbar_normal = ColorUtil.color(config.getString("actionbar.normal"));
        actionbar_witherbow = ColorUtil.color(config.getString("actionbar.witherbow"));
        friendlybreak_kick_enabled = config.getBoolean("friendlybreak_kick.enabled");
        friendlybreak_kick_max_breaks = config.getInt("friendlybreak_kick.max_breaks");
        friendlybreak_message_warning = config.getString("friendlybreak_kick.message.warning");
        friendlybreak_message_kick = config.getString("friendlybreak_kick.message.kick");
        friendlybreak_message_broadcast = config.getString("friendlybreak_kick.message.broadcast");
        anti_gap_breakbed_enabled = config.getBoolean("anti_gap_breakbed.enabled");
        anti_gap_breakbed_distance = config.getInt("anti_gap_breakbed.check-distance");
        anti_gap_breakbed_message = config.getString("anti_gap_breakbed.message");
        planinfo = new ArrayList<>(sectionKeys(config.getConfigurationSection("planinfo")));
        playertag_prefix = ColorUtil.color(config.getString("playertag.prefix"));
        playertag_suffix = ColorUtil.color(config.getString("playertag.suffix"));
        playerlist_prefix = ColorUtil.color(config.getString("playerlist.prefix"));
        playerlist_suffix = ColorUtil.color(config.getString("playerlist.suffix"));
        scoreboard_interval = config.getInt("scoreboard.interval");
        scoreboard_title = ColorUtil.colorList(config.getStringList("scoreboard.title"));
        scoreboard_you = ColorUtil.color(config.getString("scoreboard.you"));
        scoreboard_plan_time = ColorUtil.color(config.getString("scoreboard.plan_format.time", "事件倒计时： &e{next_event_time}"));
        scoreboard_plan_name = ColorUtil.color(config.getString("scoreboard.plan_format.name", " ∟ {next_event}"));
        scoreboard_team_bed_status_bed_alive = ColorUtil.color(config.getString("scoreboard.team_bed_status.bed_alive"));
        scoreboard_team_bed_status_bed_alive_empty = ColorUtil.color(config.getString("scoreboard.team_bed_status.bed_alive_empty"));
        scoreboard_team_bed_status_bed_destroyed = ColorUtil.color(config.getString("scoreboard.team_bed_status.bed_destroyed"));
        scoreboard_team_status_format_bed_alive = ColorUtil.color(config.getString("scoreboard.team_status_format.bed_alive"));
        scoreboard_team_status_format_bed_alive_empty = ColorUtil.color(config.getString("scoreboard.team_status_format.bed_alive_empty"));
        scoreboard_team_status_format_bed_destroyed = ColorUtil.color(config.getString("scoreboard.team_status_format.bed_destroyed"));
        scoreboard_team_status_format_team_dead = ColorUtil.color(config.getString("scoreboard.team_status_format.team_dead"));
        scoreboard_lines = new HashMap<>();
        for (String key : sectionKeys(config.getConfigurationSection("scoreboard.lines"))) {
            scoreboard_lines.put(key, ColorUtil.colorList(config.getStringList("scoreboard.lines." + key)));
        }
        scoreboard_team_lines = new HashMap<>();
        for (String key : sectionKeys(config.getConfigurationSection("scoreboard.team_lines"))) {
            scoreboard_team_lines.put(key, ColorUtil.color(config.getString("scoreboard.team_lines." + key)));
        }
        lobby_scoreboard_enabled = config.getBoolean("lobby_scoreboard.enabled");
        lobby_scoreboard_interval = config.getInt("lobby_scoreboard.interval");
        // 兼容两种写法: state.waiting.more_players(原始嵌套) 与 state.waiting(扁平)
        String waitingMorePlayers = config.getString("lobby_scoreboard.state.waiting.more_players");
        if (waitingMorePlayers == null) {
            waitingMorePlayers = config.getString("lobby_scoreboard.state.waiting");
        }
        if (waitingMorePlayers == null) {
            waitingMorePlayers = "&a还需&f{needplayers}&a人";
        }
        lobby_scoreboard_state_waiting_moreplayers = ColorUtil.color(waitingMorePlayers);
        String waitingMoreTeams = config.getString("lobby_scoreboard.state.waiting.more_teams");
        if (waitingMoreTeams == null) {
            waitingMoreTeams = config.getString("lobby_scoreboard.state.more_teams");
        }
        if (waitingMoreTeams == null) {
            waitingMoreTeams = "&a还需&f{needteams}&a队";
        }
        lobby_scoreboard_state_waiting_moreteams = ColorUtil.color(waitingMoreTeams);
        lobby_scoreboard_state_countdown = ColorUtil.color(config.getString("lobby_scoreboard.state.countdown", "&e{countdown}"));
        lobby_scoreboard_title = ColorUtil.colorList(config.getStringList("lobby_scoreboard.title"));
        lobby_scoreboard_lines = new ArrayList<>();
        for (String w : config.getStringList("lobby_scoreboard.lines")) {
            String line = ColorUtil.color(w);
            if (lobby_scoreboard_lines.size() < 15) {
                if (lobby_scoreboard_lines.contains(line)) {
                    lobby_scoreboard_lines.add(conflict(lobby_scoreboard_lines, line));
                } else {
                    lobby_scoreboard_lines.add(line);
                }
            }
        }
        loadGameConfig();
        loadImages();
        if (fast_respawn) {
            BedwarsRel.getInstance().getConfig().set("die-on-void", false);
            BedwarsRel.getInstance().saveConfig();
        }

        isBedwarsXPEnabled = Main.getInstance().getServer().getPluginManager().isPluginEnabled("SBedwarsXP");
        String chatPrefix = BedwarsRel.getInstance().getConfig().getString("chat-prefix");
        bwrelPrefix = ColorUtil.color((chatPrefix == null ? "" : chatPrefix) + " ");
        hasKeptInventory = BedwarsRel.getInstance().getBooleanConfig("keep-inventory-on-death", false);
        Bukkit.getConsoleSender().sendMessage(prefix + Main.getInstance().getLocaleConfig().getLanguage("config_success"));
    }

    public static FileConfiguration getConfig() {
        return file_config;
    }

    private static String conflict(List<String> lines, String line) {
        String l = line;
        while (lines.contains(l)) {
            l = l + "§r";
        }
        return l;
    }

    /**
     * 安全读取配置节下的键, 配置节不存在时返回空集合(避免用户精简配置后加载失败)
     */
    private static Set<String> sectionKeys(ConfigurationSection section) {
        if (section == null) {
            return Collections.emptySet();
        }
        return section.getKeys(false);
    }

    /**
     * 安全读取列表中第一个 Map 元素(如物品/护甲配置), 缺失时返回空 Map 而不是抛异常
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> firstMap(FileConfiguration config, String path) {
        try {
            List<?> list = config.getList(path);
            if (list != null && !list.isEmpty() && list.get(0) instanceof Map) {
                return (Map<String, Object>) list.get(0);
            }
        } catch (Exception ignored) {
        }
        return new HashMap<>();
    }

    public static void setShop(String game, Location location, String type) {
        File file = getGameFile();
        FileConfiguration filec = YamlConfiguration.loadConfiguration(file);
        List<String> loc = new ArrayList<>();
        if (filec.getStringList(game + ".shop." + type) != null) {
            loc.addAll(filec.getStringList(game + ".shop." + type));
        }
        loc.add(location.getWorld().getName() + ", " + location.getX() + ", " + location.getY() + ", " + location.getZ() + ", " + location.getYaw() + ", " + location.getPitch());
        filec.set(game + ".shop." + type, loc);
        try {
            filec.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
        loadGameConfig();
    }

    public static void removeShop(String data) {
        File file = getGameFile();
        FileConfiguration filec = YamlConfiguration.loadConfiguration(file);
        String path = data.split(" - ")[0];
        List<String> loc = new ArrayList<>();
        if (filec.getStringList(path) != null) {
            loc.addAll(filec.getStringList(path));
        }
        loc.remove(data.split(" - ")[1]);
        filec.set(path, loc);
        try {
            filec.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
        loadGameConfig();
    }

    private static void loadGameConfig() {
        File folder = new File(Main.getInstance().getDataFolder(), "/");
        if (!folder.exists()) {
            folder.mkdirs();
        }
        File file = new File(folder.getAbsolutePath() + "/game.yml");
        game_shop_item = new HashMap<>();
        game_shop_shops = new HashMap<>();
        int shopId = 0;
        if (!file.exists()) {
            return;
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        for (String game : config.getKeys(false)) {
            ConfigurationSection configSec = config.getConfigurationSection(game);
            if (configSec == null || !configSec.contains("shop")) {
                continue;
            }
            ConfigurationSection configss = configSec.getConfigurationSection("shop");
            if (configss != null && configss.contains("item")) {
                List<String> shopItems = configss.getStringList("item");
                game_shop_item.put(game, shopItems);
                for (String shop : shopItems) {
                    game_shop_shops.put(shopId + "", game + ".shop.item - " + shop);
                    shopId++;
                }
            }
        }
    }

    private static void loadImages() {
        image_maps = new ArrayList<MapView>();
        File folder = new File(Main.getInstance().getDataFolder(), "/images");
        if (!folder.exists()) {
            folder.mkdirs();
            try {
                writeToLocal(folder.getPath() + "/README.txt", Main.getInstance().getResource("images/README.txt"));
                writeToLocal(folder.getPath() + "/1.jpg", Main.getInstance().getResource("images/1.jpg"));
            } catch (Exception e) {
            }
        }
        for (File file : folder.listFiles()) {
            if (!isImage(file)) {
                continue;
            }
            try {
                MapView map = Bukkit.createMap(Bukkit.getWorlds().get(0));
                map.setCenterX(Integer.MAX_VALUE);
                map.setCenterZ(Integer.MAX_VALUE);
                BufferedImage bufferedImage = ImageIO.read(file);
                int x = (128 - bufferedImage.getWidth()) / 2;
                int y = (128 - bufferedImage.getHeight()) / 2;
                map.addRenderer(new MapRenderer() {

                    @Override
                    public void render(MapView mapView, MapCanvas mapCanvas, Player p) {
                        mapCanvas.drawImage(x, y, bufferedImage);
                    }
                });
                map.setScale(Scale.CLOSEST);
                image_maps.add(map);
            } catch (IOException e) {
            }
        }
    }

    private static boolean isImage(File file) {
        try {
            return ImageIO.read(file) != null;
        } catch (Exception ex) {
            return false;
        }
    }

    private static void writeToLocal(String destination, InputStream input) throws IOException {
        int index;
        byte[] bytes = new byte[1024];
        FileOutputStream downloadFile = new FileOutputStream(destination);
        while ((index = input.read(bytes)) != -1) {
            downloadFile.write(bytes, 0, index);
            downloadFile.flush();
        }
        downloadFile.close();
        input.close();
    }

    private static File getGameFile() {
        File folder = new File(Main.getInstance().getDataFolder(), "/");
        if (!folder.exists()) {
            folder.mkdirs();
        }
        File file = new File(folder.getAbsolutePath() + "/game.yml");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
            }
        }
        return file;
    }

    public static String getLanguage(String path) {
        return ColorUtil.color(language_config.getString(path, "null"));
    }

    public static List<String> getLanguageList(String path) {
        if (language_config.contains(path) && language_config.isList(path)) {
            return ColorUtil.colorList(language_config.getStringList(path));
        }
        return Collections.singletonList("null");
    }
}
