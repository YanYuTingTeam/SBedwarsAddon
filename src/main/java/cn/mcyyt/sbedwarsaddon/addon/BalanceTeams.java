package cn.mcyyt.sbedwarsaddon.addon;

import cn.mcyyt.sbedwarsaddon.config.Config;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.screamingsandals.bedwars.api.RunningTeam;
import org.screamingsandals.bedwars.api.Team;
import org.screamingsandals.bedwars.api.events.BedwarsGameStartEvent;
import org.screamingsandals.bedwars.api.game.Game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * BedwarsRel 风格的优先平均分队：
 * 在 BedwarsGameStartEvent (HIGHEST) 抢在 ScreamingBedWars 自己的 joinRandomTeam 之前，
 * 把所有尚未选队的玩家按“全队人数最少优先（含空队）”均匀分配到所有已配置队伍，
 * 避免 3 人被 SBW 分成 2 红 1 蓝的问题。
 */
public class BalanceTeams implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGameStart(BedwarsGameStartEvent event) {
        if (!Config.balance_teams) {
            return;
        }
        Game game = event.getGame();
        if (game == null) {
            return;
        }
        List<Team> allTeams = new ArrayList<>(game.getAvailableTeams());
        if (allTeams.isEmpty()) {
            return;
        }

        // 统计各队当前已选人数，同时收集所有未选队玩家
        Map<String, Integer> counts = new HashMap<>();
        for (Team team : allTeams) {
            if (team != null && team.getName() != null) {
                counts.put(team.getName(), 0);
            }
        }

        List<Player> unassigned = new ArrayList<>();
        for (Player player : game.getConnectedPlayers()) {
            if (player == null || !player.isOnline()) {
                continue;
            }
            RunningTeam existing = game.getTeamOfPlayer(player);
            if (existing != null && existing.getName() != null) {
                counts.put(existing.getName(), counts.getOrDefault(existing.getName(), 0) + 1);
            } else {
                unassigned.add(player);
            }
        }

        if (unassigned.isEmpty()) {
            return;
        }

        // 打乱未选队玩家顺序，保证随机公平
        Collections.shuffle(unassigned, ThreadLocalRandom.current());

        for (Player player : unassigned) {
            int minCount = Integer.MAX_VALUE;
            List<Team> candidates = new ArrayList<>();
            for (Team team : allTeams) {
                if (team == null || team.getName() == null) {
                    continue;
                }
                int current = counts.getOrDefault(team.getName(), 0);
                int max = Math.max(1, team.getMaxPlayers());
                if (current >= max) {
                    continue;
                }
                if (current < minCount) {
                    minCount = current;
                    candidates.clear();
                    candidates.add(team);
                } else if (current == minCount) {
                    candidates.add(team);
                }
            }
            if (candidates.isEmpty()) {
                break;
            }
            Team chosen = candidates.size() == 1
                    ? candidates.get(0)
                    : candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
            try {
                game.selectPlayerTeam(player, chosen);
                counts.put(chosen.getName(), counts.getOrDefault(chosen.getName(), 0) + 1);
            } catch (Throwable ignored) {
            }
        }
    }
}
