package cn.mcyyt.sbedwarsaddon.addon;

import io.github.bedwarsrel.game.Game;
import io.github.bedwarsrel.game.GameState;
import lombok.Getter;
import cn.mcyyt.sbedwarsaddon.arena.Arena;
import cn.mcyyt.sbedwarsaddon.arena.ArenaTask;
import cn.mcyyt.sbedwarsaddon.utils.BedwarsUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.function.Consumer;

public class TeleportTask {

    private ArenaTask teleportTask;
    @Getter
    private final Game game;
    @Getter
    private final Arena arena;
    private final List<Integer> warningTimes = Arrays.asList(15, 10, 5, 4, 3, 2, 1);

    public TeleportTask(Arena arena) {
        this.arena = arena;
        this.game = arena.getGame();
    }

    public void startTask() {
        if (teleportTask != null || arena.isOver() || game.getState() != GameState.RUNNING) return;
        teleportTask = arena.getTasks().repeat(new Consumer<ArenaTask>() {
            int countdown = 75;

            @Override
            public void accept(ArenaTask task) {
                countdown--;
                if (warningTimes.contains(countdown)) {
                    for (Player player : game.getPlayers()) {
                        if (player == null || !player.isOnline()) continue;
                        player.sendMessage("§e§l" + countdown + "§c§l秒后将集体绝杀传送!");
                    }
                }

                if (countdown <= 0) {
                    teleportToRandomPlayer();
                    countdown = 75;
                }
            }
        }, 0L, 20L);
    }

    private void teleportToRandomPlayer() {
        List<Player> alivePlayers = game.getPlayers().stream()
                .filter(player -> !BedwarsUtil.isSpectator(player))
                .filter(Objects::nonNull)
                .filter(OfflinePlayer::isOnline)
                .collect(Collectors.toList());

        if (alivePlayers.isEmpty()) {
            stopTask();
            return;
        }

        Player target = alivePlayers.get(new Random().nextInt(alivePlayers.size()));
        for (Player player : alivePlayers) {
            if (player.equals(target) || BedwarsUtil.isSpectator(player)) continue;
            player.teleport(target.getLocation());
        }
    }

    public void stopTask() {
        if (teleportTask != null) {
            teleportTask.cancel();
            teleportTask = null;
        }
    }
}