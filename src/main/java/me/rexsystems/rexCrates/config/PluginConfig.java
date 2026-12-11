package me.rexsystems.rexCrates.config;

import me.rexsystems.rexCrates.RexCrates;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

public final class PluginConfig {

    private final RexCrates plugin;

    public PluginConfig(RexCrates plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        new ConfigAutoUpdater(plugin).update();
        plugin.reloadConfig();
    }

    public boolean sneakSkipsAnimation() {
        return plugin.getConfig().getBoolean("settings.sneak-skips-animation", true);
    }

    public boolean requireFreeSlot() {
        return plugin.getConfig().getBoolean("settings.require-free-slot", true);
    }

    public boolean useVirtualKeys() {
        return plugin.getConfig().getBoolean("settings.use-virtual-keys", true);
    }

    public boolean leftClickPreview() {
        return plugin.getConfig().getBoolean("settings.left-click-preview", true);
    }

    /** What a right-click without a key does: push, preview, or message. */
    public String noKeyAction() {
        String value = plugin.getConfig().getString("settings.no-key-action", "push");
        return value == null ? "push" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public double pushBackStrength() {
        return Math.max(0.0, plugin.getConfig().getDouble("settings.push-back-strength", 0.8));
    }

    public int saveIntervalSeconds() {
        return Math.max(10, plugin.getConfig().getInt("settings.save-interval-seconds", 60));
    }

    public Material guiFiller() {
        return material("gui.filler", Material.BLACK_STAINED_GLASS_PANE);
    }

    public Material guiPointer() {
        return material("gui.pointer", Material.LIME_STAINED_GLASS_PANE);
    }

    public boolean rainbowBorder() {
        return plugin.getConfig().getBoolean("gui.rainbow-border", true);
    }

    public Material previewPrevious() {
        return material("gui.preview-previous", Material.ARROW);
    }

    public Material previewNext() {
        return material("gui.preview-next", Material.ARROW);
    }

    public List<String> previewChanceLines() {
        return plugin.getConfig().getStringList("gui.preview-chance-lines");
    }

    public String raw(String path) {
        String value = plugin.getConfig().getString("messages." + path);
        return value == null ? "" : value;
    }

    public String prefix() {
        return raw("prefix");
    }

    public List<String> helpLines() {
        List<String> lines = plugin.getConfig().getStringList("messages.help");
        String prefix = prefix();
        List<String> withPrefix = new ArrayList<>();
        for (String line : lines) {
            withPrefix.add(line == null ? "" : line.replace("{prefix}", prefix).replace("<prefix>", prefix));
        }
        return withPrefix;
    }

    private Material material(String path, Material fallback) {
        String name = plugin.getConfig().getString(path);
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material material = Material.matchMaterial(name.trim());
        return material == null || !material.isItem() || material.isAir() ? fallback : material;
    }
}
