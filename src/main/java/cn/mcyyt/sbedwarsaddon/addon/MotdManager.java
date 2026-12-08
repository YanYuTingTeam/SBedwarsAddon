package cn.mcyyt.sbedwarsaddon.addon;

import cn.mcyyt.sbedwarsaddon.config.Config;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;
import org.screamingsandals.bedwars.api.BedwarsAPI;
import org.screamingsandals.bedwars.api.game.Game;
import org.screamingsandals.bedwars.api.game.GameStatus;

/**
 * 多房间子服 MOTD 管理，方便外部跨服匹配/加入插件根据 MOTD 判断房间余量：
 * - waiting: 正常可加入(有多个空位等待房间)
 * - last_room_waiting: 仅剩最后一个等待房间(仍有空位)
 * - last_room_full: 仅剩最后一个等待房间且已满人
 * - all_full: 所有房间都已满人或均在运行/重建中(无可用空位)
 * - no_game: 无已启用房间
 */
public class MotdManager implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onServerListPing(ServerListPingEvent event) {
        if (!Config.motd_enabled) {
            return;
        }
        int activeTotal = 0;
        int waitingTotal = 0;
        int waitingAvailable = 0;
        int waitingFull = 0;
        int runningCount = 0;
        int rebuildingCount = 0;

        try {
            for (Game game : BedwarsAPI.getInstance().getGames()) {
                if (game == null) {
                    continue;
                }
                GameStatus status = game.getStatus();
                if (status == null || status == GameStatus.DISABLED) {
                    continue;
                }
                activeTotal++;
                if (status == GameStatus.WAITING) {
                    waitingTotal++;
                    int players = game.countConnectedPlayers();
                    int maxPlayers = Math.max(1, game.getMaxPlayers());
                    if (players < maxPlayers) {
                        waitingAvailable++;
                    } else {
                        waitingFull++;
                    }
                } else if (status == GameStatus.RUNNING || status == GameStatus.GAME_END_CELEBRATING) {
                    runningCount++;
                } else if (status == GameStatus.REBUILDING) {
                    rebuildingCount++;
                }
            }
        } catch (Throwable ignored) {
            return;
        }

        String template;
        if (activeTotal == 0) {
            template = Config.motd_no_game;
        } else if (waitingAvailable == 0) {
            if (waitingTotal == 1 && waitingFull == 1) {
                template = Config.motd_last_room_full;
            } else {
                template = Config.motd_all_full;
            }
        } else if (waitingAvailable == 1) {
            template = Config.motd_last_room_waiting;
        } else {
            template = Config.motd_waiting;
        }

        if (template == null || template.isEmpty()) {
            return;
        }

        String motd = template
                .replace("{waiting}", String.valueOf(waitingTotal))
                .replace("{available}", String.valueOf(waitingAvailable))
                .replace("{full}", String.valueOf(waitingFull))
                .replace("{running}", String.valueOf(runningCount))
                .replace("{rebuilding}", String.valueOf(rebuildingCount))
                .replace("{total}", String.valueOf(activeTotal))
                .replace("{players}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{maxplayers}", String.valueOf(event.getMaxPlayers()));

        event.setMotd(motd);
    }
}
