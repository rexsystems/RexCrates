package me.rexsystems.rexCrates.placed;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

public record BlockPos(String world, int x, int y, int z) {

    public static BlockPos of(Block block) {
        return new BlockPos(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    public World bukkitWorld() {
        return Bukkit.getWorld(world);
    }

    /** Block corner location, or null when the world is not loaded. */
    public Location location() {
        World loaded = bukkitWorld();
        return loaded == null ? null : new Location(loaded, x, y, z);
    }

    public Location center() {
        World loaded = bukkitWorld();
        return loaded == null ? null : new Location(loaded, x + 0.5, y + 0.5, z + 0.5);
    }

    public int chunkX() {
        return x >> 4;
    }

    public int chunkZ() {
        return z >> 4;
    }

    public boolean isLoaded() {
        World loaded = bukkitWorld();
        return loaded != null && loaded.isChunkLoaded(chunkX(), chunkZ());
    }

    public String serialize() {
        return world + ";" + x + ";" + y + ";" + z;
    }

    public static BlockPos parse(String raw) {
        if (raw == null) {
            return null;
        }
        String[] parts = raw.split(";");
        if (parts.length != 4) {
            return null;
        }
        try {
            return new BlockPos(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
