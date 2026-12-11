package me.rexsystems.rexCrates.util;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class Sounds {

    private Sounds() {
    }

    public static Sound resolve(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String key = name.trim().toUpperCase(Locale.ROOT).replace('.', '_').replace(' ', '_').replace('-', '_');
        try {
            return Sound.valueOf(key);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /**
     * Plays a sound by enum name (ENTITY_PLAYER_LEVELUP) or by key (entity.player.levelup, custom:sound).
     */
    public static void play(Player player, String name, float volume, float pitch) {
        if (player == null || name == null || name.isBlank()) {
            return;
        }
        Location at = player.getLocation();
        String trimmed = name.trim();
        if (trimmed.contains(".") || trimmed.contains(":")) {
            player.playSound(at, trimmed.toLowerCase(Locale.ROOT), volume, pitch);
            return;
        }
        Sound sound = resolve(trimmed);
        if (sound != null) {
            player.playSound(at, sound, volume, pitch);
        }
    }
}
