package me.rexsystems.rexCrates;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

public final class Keys {

    private Keys() {
    }

    /** Stored on a physical key item. Value is the crate id. */
    public static NamespacedKey key(Plugin plugin) {
        return new NamespacedKey(plugin, "key");
    }

    /** Stored on a hologram text display so it can be found again. */
    public static NamespacedKey hologram(Plugin plugin) {
        return new NamespacedKey(plugin, "hologram");
    }

    /** Stored on menu items that should never leave a menu. */
    public static NamespacedKey menuItem(Plugin plugin) {
        return new NamespacedKey(plugin, "menu_item");
    }
}
