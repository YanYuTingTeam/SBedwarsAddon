package cn.mcyyt.sbedwarsaddon.utils;

import io.github.bedwarsrel.game.Game;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 额外计分板变量。
 *
 * 兼容其他计分板插件的写法:
 * - %servertime_格式%            服务器当前时间, 格式为 SimpleDateFormat 模式
 * - %bedwars_current_game%       当前地图名
 * - %bedwars_current_game_players%    当前玩家数
 * - %bedwars_current_game_maxplayers% 地图最大人数
 *
 * 以及本插件的简写:
 * - {status}   等待时是倒计时秒数, 游戏中是剩余时间(mm:ss)
 * - {plan}     当前时间轴计划文本
 * - {deaths}   同 {dies}
 */
public final class ScoreboardExtras {

    private static final Pattern SERVER_TIME = Pattern.compile("%servertime_([^%]*)%");
    private static final String DEFAULT_TIME_FORMAT = "yyyy-MM-dd HH:mm";

    private ScoreboardExtras() {
    }

    public static String expand(String line, Game game, String status, String plan) {
        if (line == null || line.isEmpty()) {
            return line;
        }

        // %servertime_格式%
        if (line.indexOf('%') >= 0) {
            Matcher matcher = SERVER_TIME.matcher(line);
            while (matcher.find()) {
                String value = formatNow(matcher.group(1));
                line = line.replace(matcher.group(0), value);
            }
            if (game != null) {
                line = line.replace("%bedwars_current_game_maxplayers%", String.valueOf(game.getMaxPlayers()))
                        .replace("%bedwars_current_game_players%", String.valueOf(game.getPlayers().size()))
                        .replace("%bedwars_current_game%", game.getName())
                        .replace("%bedwars_current_game_status%", status == null ? "" : status);
            }
        }

        if (line.indexOf('{') >= 0) {
            if (status != null) {
                line = line.replace("{status}", status);
            }
            if (plan != null) {
                line = line.replace("{plan}", plan);
            }
        }
        // 计划文本/事件名里可能带 & 颜色符号, 这里统一翻译一次, 避免计分板显示原始 &7 代码
        return ColorUtil.color(line);
    }

    private static String formatNow(String pattern) {
        try {
            return new SimpleDateFormat(pattern == null || pattern.isEmpty() ? DEFAULT_TIME_FORMAT : pattern).format(new Date());
        } catch (Exception ignored) {
            return new SimpleDateFormat(DEFAULT_TIME_FORMAT).format(new Date());
        }
    }
}
