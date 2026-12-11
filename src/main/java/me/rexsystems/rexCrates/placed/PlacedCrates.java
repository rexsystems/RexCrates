package me.rexsystems.rexCrates.placed;

import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.util.SchedulerUtils;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Blocks that act as crates, saved in locations.yml.
 */
public final class PlacedCrates {

    private final RexCrates plugin;
    private final File file;
    private final Map<BlockPos, String> placed = new ConcurrentHashMap<>();
    private final Object saveLock = new Object();

    public PlacedCrates(RexCrates plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "locations.yml");
    }

    public void load() {
        placed.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String raw : yaml.getStringList("crates")) {
            int split = raw.indexOf('=');
            if (split <= 0) {
                continue;
            }
            BlockPos pos = BlockPos.parse(raw.substring(0, split));
            String crateId = raw.substring(split + 1).trim();
            if (pos != null && !crateId.isEmpty()) {
                placed.put(pos, crateId);
            }
        }
    }

    public String crateAt(BlockPos pos) {
        return pos == null ? null : placed.get(pos);
    }

    public boolean isCrate(BlockPos pos) {
        return pos != null && placed.containsKey(pos);
    }

    public void put(BlockPos pos, String crateId) {
        placed.put(pos, crateId);
        saveAsync();
    }

    public String remove(BlockPos pos) {
        String removed = placed.remove(pos);
        if (removed != null) {
            saveAsync();
        }
        return removed;
    }

    public Map<BlockPos, String> snapshot() {
        return new LinkedHashMap<>(placed);
    }

    public List<BlockPos> inChunk(String world, int chunkX, int chunkZ) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : placed.keySet()) {
            if (pos.world().equals(world) && pos.chunkX() == chunkX && pos.chunkZ() == chunkZ) {
                found.add(pos);
            }
        }
        return found;
    }

    public void saveAsync() {
        Map<BlockPos, String> copy = snapshot();
        SchedulerUtils.runAsync(plugin, () -> write(copy));
    }

    public void saveNow() {
        write(snapshot());
    }

    private void write(Map<BlockPos, String> copy) {
        synchronized (saveLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.options().setHeader(List.of("Placed crates. Use /rexcrates set and /rexcrates remove instead of editing this file."));
            List<String> lines = new ArrayList<>();
            for (Map.Entry<BlockPos, String> entry : copy.entrySet()) {
                lines.add(entry.getKey().serialize() + "=" + entry.getValue());
            }
            yaml.set("crates", lines);
            try {
                yaml.save(file);
            } catch (IOException failure) {
                plugin.getLogger().warning("Could not save locations.yml: " + failure.getMessage());
            }
        }
    }
}
