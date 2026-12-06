package io.github.bedwarsrel.game;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;

public class Region {

    private final Game game;

    public Region(Game game) {
        this.game = game;
    }

    public World getWorld() {
        return game.getGameWorld();
    }

    public boolean isInRegion(Location location) {
        if (location == null) {
            return false;
        }
        return game.getDelegate().isLocationInArena(location);
    }

    public boolean isPlacedBlock(Block block) {
        if (block == null) {
            return false;
        }
        return game.getDelegate().getRegion().isBlockAddedDuringGame(block.getLocation());
    }

    public void addPlacedBlock(Block block, BlockState oldState) {
        if (block == null) {
            return;
        }
        game.getDelegate().getRegion().addBuiltDuringGame(block.getLocation());
    }

    public void addBreakedBlock(Block block) {
        if (block == null) {
            return;
        }
        game.getDelegate().getRegion().removeBlockBuiltDuringGame(block.getLocation());
    }
}
