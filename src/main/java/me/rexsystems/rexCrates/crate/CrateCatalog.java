package me.rexsystems.rexCrates.crate;

import me.rexsystems.rexCrates.RexCrates;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Crate definitions from crates.yml. The file is written once and never overwritten.
 */
public final class CrateCatalog {

    private final RexCrates plugin;
    private volatile Map<String, CrateDefinition> crates = Map.of();

    public CrateCatalog(RexCrates plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "crates.yml");
        if (!file.exists()) {
            plugin.saveResource("crates.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("crates");
        Map<String, CrateDefinition> loaded = new LinkedHashMap<>();
        if (root != null) {
            for (String id : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(id);
                if (section == null) {
                    continue;
                }
                try {
                    CrateDefinition definition = CrateDefinition.parse(id, section);
                    if (!definition.hasRewards()) {
                        plugin.getLogger().warning("Crate '" + id + "' has no reward with a weight above 0.");
                    }
                    loaded.put(id.toLowerCase(Locale.ROOT), definition);
                } catch (RuntimeException failure) {
                    plugin.getLogger().warning("Crate '" + id + "' could not be read: " + failure.getMessage());
                }
            }
        }
        this.crates = Collections.unmodifiableMap(loaded);
        plugin.getLogger().info("Loaded " + loaded.size() + " crate(s).");
    }

    public CrateDefinition find(String id) {
        if (id == null) {
            return null;
        }
        return crates.get(id.toLowerCase(Locale.ROOT));
    }

    public List<CrateDefinition> all() {
        return new ArrayList<>(crates.values());
    }

    public List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (CrateDefinition definition : crates.values()) {
            ids.add(definition.id());
        }
        return ids;
    }
}
