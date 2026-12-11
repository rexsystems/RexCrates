package me.rexsystems.rexCrates.papi;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.rexsystems.rexCrates.RexCrates;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * %rexcrates_keys_<crate>%, %rexcrates_keys_total%, %rexcrates_opened_<crate>%, %rexcrates_opened_total%
 */
public final class RexCratesPlaceholders extends PlaceholderExpansion {

    private final RexCrates plugin;

    public RexCratesPlaceholders(RexCrates plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "rexcrates";
    }

    @Override
    public @NotNull String getAuthor() {
        return "RexSystems";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return "";
        }
        String key = params.toLowerCase(Locale.ROOT);
        if (key.equals("keys_total")) {
            return Integer.toString(plugin.data().totalKeys(player.getUniqueId()));
        }
        if (key.equals("opened_total")) {
            return Integer.toString(plugin.data().totalOpened(player.getUniqueId()));
        }
        if (key.startsWith("keys_")) {
            return Integer.toString(plugin.data().keys(player.getUniqueId(), key.substring("keys_".length())));
        }
        if (key.startsWith("opened_")) {
            return Integer.toString(plugin.data().opened(player.getUniqueId(), key.substring("opened_".length())));
        }
        return null;
    }
}
