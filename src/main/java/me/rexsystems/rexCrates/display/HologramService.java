package me.rexsystems.rexCrates.display;

import me.rexsystems.rexCrates.Keys;
import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import me.rexsystems.rexCrates.placed.BlockPos;
import me.rexsystems.rexCrates.util.Messages;
import me.rexsystems.rexCrates.util.SchedulerUtils;
import me.rexsystems.rexCrates.util.TextParser;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A text display above each placed crate that has a hologram turned on.
 * The displays are not saved with the world; they are spawned again when their chunk loads.
 */
public final class HologramService {

    private final RexCrates plugin;
    private final Map<BlockPos, TextDisplay> displays = new ConcurrentHashMap<>();

    public HologramService(RexCrates plugin) {
        this.plugin = plugin;
    }

    public void spawnAll() {
        for (Map.Entry<BlockPos, String> entry : plugin.placed().snapshot().entrySet()) {
            spawn(entry.getKey());
        }
    }

    /** Schedules a (re)spawn on the region that owns the block. */
    public void spawn(BlockPos pos) {
        Location at = pos.location();
        if (at == null) {
            return;
        }
        SchedulerUtils.runAtLocation(plugin, at, () -> spawnHere(pos));
    }

    /** Must run on the thread that owns the block's region. */
    public void spawnHere(BlockPos pos) {
        removeTracked(pos);
        CrateDefinition crate = plugin.catalog().find(plugin.placed().crateAt(pos));
        if (crate == null || !crate.hologram().enabled() || crate.hologram().lines().isEmpty() || !pos.isLoaded()) {
            return;
        }
        Location at = pos.location();
        if (at == null) {
            return;
        }
        at.add(0.5, crate.hologram().offsetY(), 0.5);
        Component text = text(crate);
        TextDisplay display = at.getWorld().spawn(at, TextDisplay.class, spawned -> {
            spawned.setPersistent(false);
            spawned.text(text);
            spawned.setBillboard(Display.Billboard.CENTER);
            spawned.setAlignment(TextDisplay.TextAlignment.CENTER);
            spawned.setShadowed(true);
            spawned.setSeeThrough(false);
            spawned.setDefaultBackground(false);
            spawned.setBackgroundColor(org.bukkit.Color.fromARGB(0, 0, 0, 0));
            spawned.getPersistentDataContainer().set(Keys.hologram(plugin), PersistentDataType.STRING, pos.serialize());
        });
        displays.put(pos, display);
    }

    public void onChunkLoad(String world, int chunkX, int chunkZ) {
        for (BlockPos pos : plugin.placed().inChunk(world, chunkX, chunkZ)) {
            TextDisplay current = displays.get(pos);
            if (current == null || !current.isValid()) {
                spawnHere(pos);
            }
        }
    }

    /** Removes a display that carries our tag but is not tracked, for example after a crash. */
    public void removeIfOrphan(Entity entity) {
        if (!(entity instanceof TextDisplay display)) {
            return;
        }
        String tag = display.getPersistentDataContainer().get(Keys.hologram(plugin), PersistentDataType.STRING);
        if (tag == null) {
            return;
        }
        BlockPos pos = BlockPos.parse(tag);
        if (pos == null || displays.get(pos) != display) {
            display.remove();
        }
    }

    public void remove(BlockPos pos) {
        removeTracked(pos);
    }

    public void refreshAll() {
        for (BlockPos pos : new ArrayList<>(displays.keySet())) {
            removeTracked(pos);
        }
        spawnAll();
    }

    public void shutdown() {
        List<TextDisplay> all = new ArrayList<>(displays.values());
        displays.clear();
        if (SchedulerUtils.isFolia()) {
            // Not persistent, so they are gone after the restart anyway.
            return;
        }
        for (TextDisplay display : all) {
            try {
                display.remove();
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void removeTracked(BlockPos pos) {
        TextDisplay old = displays.remove(pos);
        if (old != null) {
            SchedulerUtils.runForEntity(plugin, old, old::remove);
        }
    }

    private Component text(CrateDefinition crate) {
        Component combined = Component.empty();
        List<String> lines = crate.hologram().lines();
        Map<String, String> tokens = Map.of(
                "crate", crate.displayName(),
                "rewards", Integer.toString(crate.rewards().size()));
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                combined = combined.append(Component.newline());
            }
            combined = combined.append(TextParser.parse(Messages.rich(lines.get(i), tokens)));
        }
        return combined;
    }
}
