package io.github.bedwarsrel.game;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.screamingsandals.bedwars.api.RunningTeam;
import org.screamingsandals.bedwars.api.game.GameStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BedwarsRel compatible view of a ScreamingBedwars game.
 */
public class Game {

    private final org.screamingsandals.bedwars.api.game.Game delegate;
    private final GameCycle cycle = new GameCycle(this);
    private final Region region = new Region(this);
    private final Map<Player, PlayerSettings> playerSettings = new HashMap<Player, PlayerSettings>();
    private final List<BukkitTask> runningTasks = new ArrayList<BukkitTask>();
    private final Map<Player, Player> lastDamagers = new HashMap<Player, Player>();
    private final Map<String, Team> teams = new LinkedHashMap<String, Team>();

    private int timeLeft = -1;
    private int time;
    private boolean over;

    public Game(org.screamingsandals.bedwars.api.game.Game delegate) {
        this.delegate = delegate;
    }

    public org.screamingsandals.bedwars.api.game.Game getDelegate() {
        return delegate;
    }

    public String getName() {
        return delegate.getName();
    }

    public GameState getState() {
        return GameState.fromStatus(delegate.getStatus());
    }

    public GameCycle getCycle() {
        return cycle;
    }

    public Region getRegion() {
        return region;
    }

    public World getGameWorld() {
        return delegate.getGameWorld();
    }

    public List<Team> getTeamList() {
        List<Team> result = new ArrayList<Team>();
        for (org.screamingsandals.bedwars.api.Team team : delegate.getAvailableTeams()) {
            result.add(getTeam(team.getName()));
        }
        return result;
    }

    public HashMap<String, Team> getTeams() {
        HashMap<String, Team> result = new HashMap<String, Team>();
        for (org.screamingsandals.bedwars.api.Team team : delegate.getAvailableTeams()) {
            result.put(team.getName(), getTeam(team.getName()));
        }
        return result;
    }

    public Team getTeam(String name) {
        if (name == null) {
            return null;
        }
        Team cached = teams.get(name);
        if (cached != null) {
            return cached;
        }
        org.screamingsandals.bedwars.api.Team apiTeam = delegate.getTeamFromName(name);
        if (apiTeam == null) {
            return null;
        }
        Team team = new Team(this, apiTeam);
        teams.put(name, team);
        return team;
    }

    public Team getPlayerTeam(Player player) {
        org.screamingsandals.bedwars.api.Team team = delegate.getTeamOfPlayer(player);
        if (team == null) {
            return null;
        }
        return getTeam(team.getName());
    }

    public ArrayList<Player> getPlayers() {
        return new ArrayList<Player>(delegate.getConnectedPlayers());
    }

    public List<Player> getFreePlayers() {
        List<Player> result = new ArrayList<Player>();
        for (Player player : delegate.getConnectedPlayers()) {
            if (delegate.getTeamOfPlayer(player) == null) {
                result.add(player);
            }
        }
        return result;
    }

    public Map<Player, PlayerSettings> getPlayerSettings() {
        return playerSettings;
    }

    public PlayerSettings getPlayerSettings(Player player) {
        PlayerSettings settings = playerSettings.get(player);
        if (settings == null) {
            settings = new PlayerSettings(player.getName());
            playerSettings.put(player, settings);
        }
        return settings;
    }

    public int getMaxPlayers() {
        return delegate.getMaxPlayers();
    }

    public int getMinPlayers() {
        return delegate.getMinPlayers();
    }

    public int getMaxLength() {
        return delegate.getGameTime();
    }

    public int getTimeLeft() {
        if (timeLeft < 0) {
            if (delegate.getStatus() == GameStatus.RUNNING) {
                timeLeft = Math.max(0, delegate.getGameTime() - delegate.getCountdown());
            } else {
                timeLeft = delegate.getGameTime();
            }
        }
        return timeLeft;
    }

    public void setTimeLeft(int timeLeft) {
        this.timeLeft = timeLeft;
    }

    public int getTime() {
        return time;
    }

    public void setTime(int time) {
        this.time = time;
        World world = delegate.getGameWorld();
        if (world != null) {
            world.setTime(time);
        }
    }

    public Location getLobby() {
        return delegate.getLobbySpawn();
    }

    public Location getLobbySpawn() {
        return delegate.getLobbySpawn();
    }

    public Location getLoc1() {
        return delegate.getPos1();
    }

    public Location getLoc2() {
        return delegate.getPos2();
    }

    public GameLobbyCountdown getLobbyCountdown() {
        if (delegate.getStatus() != GameStatus.WAITING) {
            return null;
        }
        return new GameLobbyCountdown(this);
    }

    public List<ResourceSpawner> getResourceSpawners() {
        List<ResourceSpawner> result = new ArrayList<ResourceSpawner>();
        for (org.screamingsandals.bedwars.api.game.ItemSpawner spawner : delegate.getItemSpawners()) {
            result.add(new ResourceSpawner(this, spawner));
        }
        return result;
    }

    public List<BukkitTask> getRunningTasks() {
        return runningTasks;
    }

    public void addRunningTask(BukkitTask task) {
        runningTasks.add(task);
    }

    public void removeRunningTask(BukkitTask task) {
        runningTasks.remove(task);
    }

    public boolean hasEnoughPlayers() {
        return delegate.countConnectedPlayers() >= delegate.getMinPlayers();
    }

    public boolean hasEnoughTeams() {
        int teams = 0;
        for (org.screamingsandals.bedwars.api.RunningTeam runningTeam : delegate.getRunningTeams()) {
            if (!runningTeam.getConnectedPlayers().isEmpty()) {
                teams++;
            }
        }
        return teams >= 2;
    }

    public boolean isInGame(Player player) {
        return delegate.getConnectedPlayers().contains(player);
    }

    public boolean isSpectator(Player player) {
        return delegate.isSpectator(player);
    }

    public void playerJoins(Player player) {
        delegate.joinToGame(player);
    }

    public void playerLeave(Player player, boolean remove) {
        delegate.leaveFromGame(player);
    }

    public boolean isOver() {
        return over;
    }

    public void setOver(boolean over) {
        this.over = over;
        if (over && delegate.getStatus() == GameStatus.RUNNING) {
            try {
                delegate.stop();
            } catch (Throwable ignored) {
            }
        }
    }

    public void checkGameOver() {
        if (delegate.getStatus() != GameStatus.RUNNING) {
            return;
        }
        int alive = 0;
        for (org.screamingsandals.bedwars.api.RunningTeam team : delegate.getRunningTeams()) {
            if (!team.isDead()) {
                alive++;
            }
        }
        if (alive <= 1) {
            try {
                delegate.stop();
            } catch (Throwable ignored) {
            }
        }
    }

    public void setPlayerDamager(Player player, Player damager) {
        lastDamagers.put(player, damager);
    }

    public Player getPlayerDamager(Player player) {
        return lastDamagers.get(player);
    }

    public Material getTargetMaterial() {
        for (org.screamingsandals.bedwars.api.RunningTeam team : delegate.getRunningTeams()) {
            Location target = team.getTargetBlock();
            if (target != null) {
                Material material = target.getBlock().getType();
                if (material != Material.AIR) {
                    return material;
                }
            }
        }
        for (org.screamingsandals.bedwars.api.Team team : delegate.getAvailableTeams()) {
            Location target = team.getTargetBlock();
            if (target != null && target.getBlock().getType() != Material.AIR) {
                return target.getBlock().getType();
            }
        }
        Material bed = Material.matchMaterial("BED_BLOCK");
        return bed == null ? Material.matchMaterial("BED") : bed;
    }

    public Team getTeamOfEnderChest(Block block) {
        RunningTeam team = delegate.getTeamOfChest(block);
        if (team == null) {
            return null;
        }
        return getTeam(team.getName());
    }

    /**
     * Destroys the target block (bed) of a team through the ScreamingBedwars
     * internals so the plugin registers the team as dead. Falls back to a plain
     * block removal when the internal call is unavailable.
     */
    public void destroyTargetBlock(Team team, boolean explosion) {
        RunningTeam runningTeam = team == null ? null : team.getRunningTeam();
        if (runningTeam == null) {
            return;
        }
        Location target = runningTeam.getTargetBlock();
        if (target == null) {
            return;
        }
        World world = target.getWorld();
        if (world != null) {
            target.getBlock().setType(Material.AIR);
            if (team.getTargetFeetBlock() != null) {
                team.getTargetFeetBlock().getBlock().setType(Material.AIR);
            }
        }
        try {
            Class<?> implClass = Class.forName("org.screamingsandals.bedwars.game.Game");
            if (implClass.isInstance(delegate)) {
                implClass.getMethod("bedDestroyed", Location.class, Player.class, boolean.class,
                        boolean.class, boolean.class, boolean.class)
                        .invoke(delegate, target, null, true, false, false, false);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof Game)) {
            return false;
        }
        return delegate.equals(((Game) object).delegate);
    }

    @Override
    public int hashCode() {
        return delegate.hashCode();
    }

    @Override
    public String toString() {
        return "BedwarsRelGame{" + getName() + "}";
    }

    public static Game of(org.screamingsandals.bedwars.api.game.Game delegate) {
        return delegate == null ? null : BedwarsRel.getInstance().getGameManager().wrap(delegate);
    }

    private static final class BedwarsRel {
        static io.github.bedwarsrel.BedwarsRel getInstance() {
            return io.github.bedwarsrel.BedwarsRel.getInstance();
        }
    }
}
