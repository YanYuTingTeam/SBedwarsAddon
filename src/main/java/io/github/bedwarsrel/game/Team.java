package io.github.bedwarsrel.game;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * BedwarsRel compatible view of a ScreamingBedwars team.
 */
public class Team {

    private final Game game;
    private final org.screamingsandals.bedwars.api.Team delegate;

    public Team(Game game, org.screamingsandals.bedwars.api.Team delegate) {
        this.game = game;
        this.delegate = delegate;
    }

    public org.screamingsandals.bedwars.api.Team getDelegate() {
        return delegate;
    }

    /**
     * ScreamingBedwars keeps two different team objects around: the configured
     * team ({@code game.Team}, returned by {@code getTeamFromName}) and the
     * per-game running team ({@code CurrentTeam}, returned by
     * {@code getRunningTeams}). Only the latter knows the players that are
     * actually in the team, whether the bed still exists and which chests the
     * team owns, so resolve it by name whenever we hold the configured one.
     */
    public org.screamingsandals.bedwars.api.RunningTeam getRunningTeam() {
        if (delegate instanceof org.screamingsandals.bedwars.api.RunningTeam) {
            return (org.screamingsandals.bedwars.api.RunningTeam) delegate;
        }
        try {
            for (org.screamingsandals.bedwars.api.RunningTeam candidate
                    : game.getDelegate().getRunningTeams()) {
                if (candidate.getName() != null && candidate.getName().equalsIgnoreCase(delegate.getName())) {
                    return candidate;
                }
            }
        } catch (Throwable ignored) {
            // game not running / API changed: no running team available
        }
        return null;
    }

    public Game getGame() {
        return game;
    }

    public String getName() {
        return delegate.getName();
    }

    public String getDisplayName() {
        return getChatColor() + delegate.getName();
    }

    public TeamColor getColor() {
        TeamColor mapped = TeamColor.fromApiOrNull(delegate.getColor());
        if (mapped != null) {
            return mapped;
        }
        // 地图没配 color 时 ScreamingBedwars 可能返回 null，按队伍名兜底
        TeamColor guessed = TeamColor.fromName(delegate.getName());
        return guessed != null ? guessed : TeamColor.WHITE;
    }

    public ChatColor getChatColor() {
        return getColor().getChatColor();
    }

    public List<Player> getPlayers() {
        org.screamingsandals.bedwars.api.RunningTeam runningTeam = getRunningTeam();
        if (runningTeam == null) {
            return new ArrayList<Player>();
        }
        return new ArrayList<Player>(runningTeam.getConnectedPlayers());
    }

    public int getMaxPlayers() {
        return delegate.getMaxPlayers();
    }

    /**
     * BedwarsRel semantics: a team is "dead" when its bed is gone, not when its
     * player list is empty. The scoreboard uses this to decide between the
     * "bed alive" and "bed destroyed" icons, so mapping it to
     * {@code RunningTeam.isDead()} (which only means "no players right now")
     * painted every team as destroyed.
     */
    public boolean isDead(Game game) {
        org.screamingsandals.bedwars.api.RunningTeam runningTeam = getRunningTeam();
        if (runningTeam == null) {
            return false;
        }
        try {
            // 直接以 ScreamingBedWars 的 isTargetBlockExists() 为准，避免 Addon 与 SBW 对床状态判断不一致导致重生后隐身
            return !runningTeam.isTargetBlockExists();
        } catch (Throwable ignored) {
            // 仅在旧版 API 不支持 isTargetBlockExists 时回退检查方块
        }
        Location head = runningTeam.getTargetBlock();
        if (head == null || head.getWorld() == null || game == null) {
            return false;
        }
        Material expected = game.getTargetMaterial();
        if (expected == null) {
            return false;
        }
        Material found = head.getBlock().getType();
        return found != expected;
    }

    public Location getSpawnLocation() {
        return delegate.getTeamSpawn();
    }

    public Location getTargetHeadBlock() {
        return delegate.getTargetBlock();
    }

    public Location getTargetFeetBlock() {
        Location target = delegate.getTargetBlock();
        if (target == null) {
            return null;
        }
        // BedwarsRel stores both halves of the bed; resolve the other half through
        // the arena region so that the head/foot pair is correct for every
        // bed orientation instead of blindly using the block below.
        try {
            org.screamingsandals.bedwars.api.Region region = game.getDelegate().getRegion();
            if (region != null) {
                Block neighbour = region.getBedNeighbor(target.getBlock());
                if (neighbour != null && !neighbour.getLocation().equals(target)) {
                    return neighbour.getLocation();
                }
            }
        } catch (Throwable ignored) {
            // fall through to the vertical guess
        }
        return target.clone().add(0, -1, 0);
    }

    public boolean addPlayer(Player player) {
        if (game.getState() != GameState.RUNNING && game.getState() != GameState.WAITING) {
            return false;
        }
        game.getDelegate().selectPlayerTeam(player, delegate);
        return true;
    }

    public List<Block> getChests() {
        return new ArrayList<Block>();
    }

    public void addChest(Block block) {
        org.screamingsandals.bedwars.api.RunningTeam runningTeam = getRunningTeam();
        if (runningTeam != null) {
            runningTeam.addTeamChest(block);
        }
    }

    public Inventory getInventory() {
        org.screamingsandals.bedwars.api.RunningTeam runningTeam = getRunningTeam();
        if (runningTeam == null) {
            return null;
        }
        return runningTeam.getTeamChestInventory();
    }

    public void createTeamInventory() {
        getInventory();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof Team)) {
            return false;
        }
        return delegate.equals(((Team) object).delegate);
    }

    @Override
    public int hashCode() {
        return delegate.hashCode();
    }

    @Override
    public String toString() {
        return "BedwarsRelTeam{" + getName() + "}";
    }
}
