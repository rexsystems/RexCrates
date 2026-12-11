package me.rexsystems.rexCrates.util;

import me.rexsystems.rexCrates.RexCrates;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Sends a line from config.yml messages with {prefix} and the given tokens filled in.
 */
public final class Messages {

    private final RexCrates plugin;

    public Messages(RexCrates plugin) {
        this.plugin = plugin;
    }

    public void send(CommandSender sender, String path) {
        send(sender, path, Map.of());
    }

    public void send(CommandSender sender, String path, Map<String, String> extra) {
        sendRaw(sender, plugin.config().raw(path), extra);
    }

    public void sendRaw(CommandSender sender, String template, Map<String, String> extra) {
        if (sender == null || template == null || template.isBlank()) {
            return;
        }
        String text = format(template, extra);
        if (sender instanceof Player player) {
            text = Placeholders.apply(player, text);
        }
        MessageService.send(sender, text);
    }

    public void broadcastRaw(String template, Map<String, String> extra) {
        if (template == null || template.isBlank()) {
            return;
        }
        String text = format(template, extra);
        for (Player online : Bukkit.getOnlinePlayers()) {
            MessageService.send(online, text);
        }
        MessageService.send(Bukkit.getConsoleSender(), text);
    }

    /**
     * Fills tokens that come from the plugin's own config (crate and reward names) without escaping them,
     * so their colors stay. Player input must go through the escaped tokens instead.
     */
    public static String rich(String template, Map<String, String> trusted) {
        String value = template == null ? "" : template;
        if (trusted == null) {
            return value;
        }
        for (Map.Entry<String, String> entry : trusted.entrySet()) {
            String replacement = entry.getValue() == null ? "" : entry.getValue();
            value = value.replace("{" + entry.getKey() + "}", replacement);
        }
        return value;
    }

    public String format(String template, Map<String, String> extra) {
        Map<String, String> tokens = new HashMap<>();
        if (extra != null) {
            tokens.putAll(extra);
        }
        tokens.put("prefix", plugin.config().prefix());
        return Tokens.apply(template, tokens);
    }
}
