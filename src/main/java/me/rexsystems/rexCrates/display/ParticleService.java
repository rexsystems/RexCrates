package me.rexsystems.rexCrates.display;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import me.rexsystems.rexCrates.placed.BlockPos;
import me.rexsystems.rexCrates.util.SchedulerUtils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Two particles that circle each placed crate. Each crate has its own task on its own region.
 */
public final class ParticleService {

    private final RexCrates plugin;
    private final Map<BlockPos, ScheduledTask> tasks = new ConcurrentHashMap<>();

    public ParticleService(RexCrates plugin) {
        this.plugin = plugin;
    }

    public void startAll() {
        for (BlockPos pos : plugin.placed().snapshot().keySet()) {
            start(pos);
        }
    }

    public void start(BlockPos pos) {
        stop(pos);
        CrateDefinition crate = plugin.catalog().find(plugin.placed().crateAt(pos));
        if (crate == null || !crate.particles().enabled()) {
            return;
        }
        Particle particle = resolve(crate.particles().type());
        if (particle == null) {
            plugin.getLogger().warning("Unknown particle '" + crate.particles().type() + "' on crate " + crate.id() + ".");
            return;
        }
        Location base = pos.location();
        if (base == null) {
            return;
        }
        double radius = Math.max(0.1, crate.particles().radius());
        int period = crate.particles().periodTicks();
        double[] angle = {0.0};
        ScheduledTask task = SchedulerUtils.runAtLocationTimer(plugin, base, () -> {
            if (!pos.isLoaded()) {
                return;
            }
            World world = base.getWorld();
            angle[0] += Math.PI / 10.0;
            double y = pos.y() + 0.6 + Math.sin(angle[0] / 2.0) * 0.35;
            for (int side = 0; side < 2; side++) {
                double a = angle[0] + side * Math.PI;
                double x = pos.x() + 0.5 + Math.cos(a) * radius;
                double z = pos.z() + 0.5 + Math.sin(a) * radius;
                try {
                    world.spawnParticle(particle, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
                } catch (IllegalArgumentException needsData) {
                    stop(pos);
                    return;
                }
            }
        }, 20L, period);
        tasks.put(pos, task);
    }

    public void stop(BlockPos pos) {
        ScheduledTask task = tasks.remove(pos);
        if (task != null) {
            task.cancel();
        }
    }

    public void restartAll() {
        stopAll();
        startAll();
    }

    public void stopAll() {
        for (BlockPos pos : new ArrayList<>(tasks.keySet())) {
            stop(pos);
        }
    }

    private static Particle resolve(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            return Particle.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
