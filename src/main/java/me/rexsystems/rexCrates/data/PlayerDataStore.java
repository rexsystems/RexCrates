package me.rexsystems.rexCrates.data;

import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.util.SchedulerUtils;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Virtual keys and open counts per player, saved in players.yml.
 * Every method is safe to call from any thread.
 */
public final class PlayerDataStore {

    private final RexCrates plugin;
    private final File file;
    private final Map<UUID, Map<String, Integer>> keys = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Integer>> opened = new ConcurrentHashMap<>();
    private final AtomicBoolean dirty = new AtomicBoolean(false);
    private final Object saveLock = new Object();
    private ScheduledTask saver;

    public PlayerDataStore(RexCrates plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
    }

    public void load() {
        keys.clear();
        opened.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = yaml.getConfigurationSection("players");
        if (players == null) {
            return;
        }
        for (String rawId : players.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(rawId);
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            readCounts(players.getConfigurationSection(rawId + ".keys"), keys, uuid);
            readCounts(players.getConfigurationSection(rawId + ".opened"), opened, uuid);
        }
    }

    public void startAutoSave(int periodSeconds) {
        stopAutoSave();
        saver = SchedulerUtils.runAsyncTimer(plugin, () -> {
            if (dirty.getAndSet(false)) {
                write(copy(keys), copy(opened));
            }
        }, periodSeconds, periodSeconds);
    }

    public void stopAutoSave() {
        if (saver != null) {
            saver.cancel();
            saver = null;
        }
    }

    public void saveNow() {
        dirty.set(false);
        write(copy(keys), copy(opened));
    }

    public int keys(UUID player, String crateId) {
        Map<String, Integer> owned = keys.get(player);
        if (owned == null) {
            return 0;
        }
        return owned.getOrDefault(normalize(crateId), 0);
    }

    public Map<String, Integer> allKeys(UUID player) {
        Map<String, Integer> owned = keys.get(player);
        return owned == null ? Map.of() : new LinkedHashMap<>(owned);
    }

    public int totalKeys(UUID player) {
        int total = 0;
        for (int value : allKeys(player).values()) {
            total += value;
        }
        return total;
    }

    public int addKeys(UUID player, String crateId, int amount) {
        if (amount <= 0) {
            return keys(player, crateId);
        }
        int result = keys.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>())
                .merge(normalize(crateId), amount, (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
        dirty.set(true);
        return result;
    }

    /** Removes up to the amount. Returns how many were removed. */
    public int takeKeys(UUID player, String crateId, int amount) {
        if (amount <= 0) {
            return 0;
        }
        Map<String, Integer> owned = keys.get(player);
        if (owned == null) {
            return 0;
        }
        int[] taken = {0};
        owned.computeIfPresent(normalize(crateId), (id, current) -> {
            int remove = Math.min(current, amount);
            taken[0] = remove;
            int left = current - remove;
            return left <= 0 ? null : left;
        });
        if (taken[0] > 0) {
            dirty.set(true);
        }
        return taken[0];
    }

    /** Takes exactly one key, or nothing. */
    public boolean useKey(UUID player, String crateId) {
        return takeKeys(player, crateId, 1) == 1;
    }

    public int opened(UUID player, String crateId) {
        Map<String, Integer> counts = opened.get(player);
        return counts == null ? 0 : counts.getOrDefault(normalize(crateId), 0);
    }

    public int totalOpened(UUID player) {
        Map<String, Integer> counts = opened.get(player);
        if (counts == null) {
            return 0;
        }
        int total = 0;
        for (int value : counts.values()) {
            total += value;
        }
        return total;
    }

    public void countOpen(UUID player, String crateId) {
        opened.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>()).merge(normalize(crateId), 1, Integer::sum);
        dirty.set(true);
    }

    private void write(Map<UUID, Map<String, Integer>> keyCopy, Map<UUID, Map<String, Integer>> openCopy) {
        synchronized (saveLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.options().setHeader(List.of("Virtual keys and open counts. Edit with /rexcrates give and /rexcrates take."));
            for (Map.Entry<UUID, Map<String, Integer>> entry : keyCopy.entrySet()) {
                for (Map.Entry<String, Integer> key : entry.getValue().entrySet()) {
                    yaml.set("players." + entry.getKey() + ".keys." + key.getKey(), key.getValue());
                }
            }
            for (Map.Entry<UUID, Map<String, Integer>> entry : openCopy.entrySet()) {
                for (Map.Entry<String, Integer> count : entry.getValue().entrySet()) {
                    yaml.set("players." + entry.getKey() + ".opened." + count.getKey(), count.getValue());
                }
            }
            try {
                yaml.save(file);
            } catch (IOException failure) {
                plugin.getLogger().warning("Could not save players.yml: " + failure.getMessage());
            }
        }
    }

    private static void readCounts(ConfigurationSection section, Map<UUID, Map<String, Integer>> target, UUID uuid) {
        if (section == null) {
            return;
        }
        Map<String, Integer> counts = new ConcurrentHashMap<>();
        for (String crate : section.getKeys(false)) {
            int value = section.getInt(crate, 0);
            if (value > 0) {
                counts.put(normalize(crate), value);
            }
        }
        if (!counts.isEmpty()) {
            target.put(uuid, counts);
        }
    }

    private static Map<UUID, Map<String, Integer>> copy(Map<UUID, Map<String, Integer>> source) {
        Map<UUID, Map<String, Integer>> copy = new HashMap<>();
        for (Map.Entry<UUID, Map<String, Integer>> entry : source.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                copy.put(entry.getKey(), new HashMap<>(entry.getValue()));
            }
        }
        return copy;
    }

    private static String normalize(String crateId) {
        return crateId == null ? "" : crateId.toLowerCase(Locale.ROOT);
    }
}
