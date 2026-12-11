package me.rexsystems.rexCrates.command;

import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import me.rexsystems.rexCrates.key.KeyItems;
import me.rexsystems.rexCrates.menu.PreviewMenu;
import me.rexsystems.rexCrates.open.CrateOpener;
import me.rexsystems.rexCrates.placed.BlockPos;
import me.rexsystems.rexCrates.util.MessageService;
import me.rexsystems.rexCrates.util.Messages;
import me.rexsystems.rexCrates.util.SchedulerUtils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class CratesCommand implements CommandExecutor, TabCompleter {

    private static final int MAX_AMOUNT = 100_000;

    private final RexCrates plugin;

    public CratesCommand(RexCrates plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            return help(sender);
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list" -> list(sender);
            case "preview" -> preview(sender, args);
            case "keys" -> keys(sender, args);
            case "give" -> give(sender, args);
            case "take" -> take(sender, args);
            case "open" -> forceOpen(sender, args);
            case "set" -> set(sender, args);
            case "remove" -> remove(sender);
            case "reload" -> reload(sender);
            default -> help(sender);
        };
    }

    private boolean help(CommandSender sender) {
        if (!sender.hasPermission("rexcrates.use")) {
            msg(sender, "no-permission");
            return true;
        }
        msg(sender, "help-header");
        for (String line : plugin.config().helpLines()) {
            MessageService.send(sender, line);
        }
        return true;
    }

    private boolean list(CommandSender sender) {
        if (!sender.hasPermission("rexcrates.use")) {
            msg(sender, "no-permission");
            return true;
        }
        List<CrateDefinition> crates = plugin.catalog().all();
        if (crates.isEmpty()) {
            msg(sender, "list-empty");
            return true;
        }
        msg(sender, "list-header");
        for (CrateDefinition crate : crates) {
            rich(sender, "list-line", Map.of("crate", crate.displayName()), Map.of(
                    "id", crate.id(),
                    "rewards", Integer.toString(crate.rewards().size())));
        }
        return true;
    }

    private boolean preview(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            msg(sender, "players-only");
            return true;
        }
        if (!sender.hasPermission("rexcrates.preview")) {
            msg(sender, "no-permission");
            return true;
        }
        if (args.length < 2) {
            msg(sender, "usage-preview");
            return true;
        }
        CrateDefinition crate = crate(sender, args[1]);
        if (crate == null) {
            return true;
        }
        if (!crate.preview().enabled()) {
            rich(sender, "preview-disabled", Map.of("crate", crate.displayName()), Map.of());
            return true;
        }
        PreviewMenu.open(plugin, player, crate, 0);
        return true;
    }

    private boolean keys(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexcrates.use")) {
            msg(sender, "no-permission");
            return true;
        }
        UUID target;
        String name;
        if (args.length >= 2) {
            if (!sender.hasPermission("rexcrates.keys.others")) {
                msg(sender, "no-permission");
                return true;
            }
            OfflinePlayer offline = known(args[1]);
            if (offline == null) {
                msg(sender, "player-unknown", Map.of("player", args[1]));
                return true;
            }
            target = offline.getUniqueId();
            name = offline.getName() == null ? args[1] : offline.getName();
        } else if (sender instanceof Player player) {
            target = player.getUniqueId();
            name = player.getName();
        } else {
            msg(sender, "usage-keys");
            return true;
        }
        Map<String, Integer> owned = plugin.data().allKeys(target);
        if (owned.isEmpty()) {
            msg(sender, "keys-empty", Map.of("player", name));
            return true;
        }
        msg(sender, "keys-header", Map.of("player", name));
        for (Map.Entry<String, Integer> entry : owned.entrySet()) {
            CrateDefinition crate = plugin.catalog().find(entry.getKey());
            String display = crate == null ? entry.getKey() : crate.displayName();
            rich(sender, "keys-line", Map.of("crate", display), Map.of(
                    "id", entry.getKey(),
                    "amount", Integer.toString(entry.getValue())));
        }
        return true;
    }

    // /rexcrates give <player|all> <crate> [amount] [physical|virtual]
    private boolean give(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexcrates.give")) {
            msg(sender, "no-permission");
            return true;
        }
        if (args.length < 3) {
            msg(sender, "usage-give");
            return true;
        }
        CrateDefinition crate = crate(sender, args[2]);
        if (crate == null) {
            return true;
        }
        int amount = args.length >= 4 ? amount(sender, args[3]) : 1;
        if (amount <= 0) {
            return true;
        }
        boolean virtual = args.length >= 5 && args[4].equalsIgnoreCase("virtual");

        if (args[1].equalsIgnoreCase("all") || args[1].equals("*")) {
            int count = 0;
            for (Player online : Bukkit.getOnlinePlayers()) {
                giveTo(online, crate, amount, virtual);
                count++;
            }
            rich(sender, "keys-given-all", Map.of("crate", crate.displayName()), Map.of(
                    "amount", Integer.toString(amount),
                    "count", Integer.toString(count)));
            return true;
        }

        Player online = Bukkit.getPlayerExact(args[1]);
        if (online != null) {
            giveTo(online, crate, amount, virtual);
            rich(sender, "keys-given", Map.of("crate", crate.displayName()), Map.of(
                    "player", online.getName(),
                    "amount", Integer.toString(amount)));
            return true;
        }
        if (!virtual) {
            msg(sender, "player-offline");
            return true;
        }
        OfflinePlayer offline = known(args[1]);
        if (offline == null) {
            msg(sender, "player-unknown", Map.of("player", args[1]));
            return true;
        }
        plugin.data().addKeys(offline.getUniqueId(), crate.id(), amount);
        rich(sender, "keys-given", Map.of("crate", crate.displayName()), Map.of(
                "player", offline.getName() == null ? args[1] : offline.getName(),
                "amount", Integer.toString(amount)));
        return true;
    }

    private void giveTo(Player target, CrateDefinition crate, int amount, boolean virtual) {
        Map<String, String> trusted = Map.of("crate", crate.displayName());
        Map<String, String> plain = Map.of("amount", Integer.toString(amount), "player", target.getName());
        if (virtual) {
            plugin.data().addKeys(target.getUniqueId(), crate.id(), amount);
            rich(target, "keys-received-virtual", trusted, plain);
            return;
        }
        SchedulerUtils.runForPlayer(plugin, target, () -> {
            int left = amount;
            while (left > 0) {
                ItemStack key = KeyItems.create(plugin, crate, left);
                left -= key.getAmount();
                for (ItemStack drop : target.getInventory().addItem(key).values()) {
                    target.getWorld().dropItemNaturally(target.getLocation(), drop);
                }
            }
            rich(target, "keys-received", trusted, plain);
        });
    }

    // /rexcrates take <player> <crate> <amount>
    private boolean take(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexcrates.take")) {
            msg(sender, "no-permission");
            return true;
        }
        if (args.length < 4) {
            msg(sender, "usage-take");
            return true;
        }
        OfflinePlayer offline = known(args[1]);
        if (offline == null) {
            msg(sender, "player-unknown", Map.of("player", args[1]));
            return true;
        }
        CrateDefinition crate = crate(sender, args[2]);
        if (crate == null) {
            return true;
        }
        int amount = amount(sender, args[3]);
        if (amount <= 0) {
            return true;
        }
        int taken = plugin.data().takeKeys(offline.getUniqueId(), crate.id(), amount);
        rich(sender, "keys-taken", Map.of("crate", crate.displayName()), Map.of(
                "player", offline.getName() == null ? args[1] : offline.getName(),
                "amount", Integer.toString(taken)));
        return true;
    }

    // /rexcrates open <crate> [player]
    private boolean forceOpen(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexcrates.forceopen")) {
            msg(sender, "no-permission");
            return true;
        }
        if (args.length < 2) {
            msg(sender, "usage-open");
            return true;
        }
        CrateDefinition crate = crate(sender, args[1]);
        if (crate == null) {
            return true;
        }
        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                msg(sender, "player-offline");
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            msg(sender, "usage-open");
            return true;
        }
        Player opener = target;
        SchedulerUtils.runForPlayer(plugin, opener, () ->
                plugin.opener().open(opener, crate, CrateOpener.Source.FORCED, null, false));
        return true;
    }

    private boolean set(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            msg(sender, "players-only");
            return true;
        }
        if (!sender.hasPermission("rexcrates.set")) {
            msg(sender, "no-permission");
            return true;
        }
        if (args.length < 2) {
            msg(sender, "usage-set");
            return true;
        }
        CrateDefinition crate = crate(sender, args[1]);
        if (crate == null) {
            return true;
        }
        Block block = player.getTargetBlockExact(6);
        if (block == null || block.getType().isAir()) {
            msg(sender, "no-target-block");
            return true;
        }
        BlockPos pos = BlockPos.of(block);
        String existing = plugin.placed().crateAt(pos);
        if (existing != null) {
            msg(sender, "already-a-crate", Map.of("id", existing));
            return true;
        }
        plugin.placed().put(pos, crate.id());
        plugin.holograms().spawn(pos);
        plugin.particles().start(pos);
        rich(sender, "crate-set", Map.of("crate", crate.displayName()), Map.of(
                "x", Integer.toString(pos.x()),
                "y", Integer.toString(pos.y()),
                "z", Integer.toString(pos.z())));
        return true;
    }

    private boolean remove(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            msg(sender, "players-only");
            return true;
        }
        if (!sender.hasPermission("rexcrates.set")) {
            msg(sender, "no-permission");
            return true;
        }
        Block block = player.getTargetBlockExact(6);
        if (block == null) {
            msg(sender, "no-target-block");
            return true;
        }
        BlockPos pos = BlockPos.of(block);
        String removed = plugin.placed().remove(pos);
        if (removed == null) {
            msg(sender, "not-a-crate");
            return true;
        }
        plugin.holograms().remove(pos);
        plugin.particles().stop(pos);
        msg(sender, "crate-removed", Map.of("id", removed));
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (!sender.hasPermission("rexcrates.reload")) {
            msg(sender, "no-permission");
            return true;
        }
        plugin.reloadPlugin();
        msg(sender, "reload");
        return true;
    }

    private CrateDefinition crate(CommandSender sender, String id) {
        CrateDefinition crate = plugin.catalog().find(id);
        if (crate == null) {
            msg(sender, "unknown-crate", Map.of("id", id));
        }
        return crate;
    }

    private int amount(CommandSender sender, String raw) {
        try {
            int value = Integer.parseInt(raw);
            if (value > 0 && value <= MAX_AMOUNT) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        msg(sender, "invalid-amount", Map.of("amount", raw));
        return -1;
    }

    private static OfflinePlayer known(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        return Bukkit.getOfflinePlayerIfCached(name);
    }

    private void msg(CommandSender sender, String path) {
        plugin.messages().send(sender, path);
    }

    private void msg(CommandSender sender, String path, Map<String, String> plain) {
        plugin.messages().send(sender, path, plain);
    }

    private void rich(CommandSender sender, String path, Map<String, String> trusted, Map<String, String> plain) {
        plugin.messages().sendRaw(sender, Messages.rich(plugin.config().raw(path), trusted), plain);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>();
            if (sender.hasPermission("rexcrates.use")) {
                options.add("help");
                options.add("list");
                options.add("keys");
            }
            if (sender.hasPermission("rexcrates.preview")) {
                options.add("preview");
            }
            if (sender.hasPermission("rexcrates.give")) {
                options.add("give");
            }
            if (sender.hasPermission("rexcrates.take")) {
                options.add("take");
            }
            if (sender.hasPermission("rexcrates.forceopen")) {
                options.add("open");
            }
            if (sender.hasPermission("rexcrates.set")) {
                options.add("set");
                options.add("remove");
            }
            if (sender.hasPermission("rexcrates.reload")) {
                options.add("reload");
            }
            return filter(options, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "preview", "set" -> {
                if (args.length == 2) {
                    return filter(plugin.catalog().ids(), args[1]);
                }
            }
            case "open" -> {
                if (args.length == 2) {
                    return filter(plugin.catalog().ids(), args[1]);
                }
                if (args.length == 3) {
                    return filter(onlineNames(), args[2]);
                }
            }
            case "keys" -> {
                if (args.length == 2 && sender.hasPermission("rexcrates.keys.others")) {
                    return filter(onlineNames(), args[1]);
                }
            }
            case "give", "take" -> {
                if (args.length == 2) {
                    List<String> names = onlineNames();
                    if (sub.equals("give")) {
                        names.add("all");
                    }
                    return filter(names, args[1]);
                }
                if (args.length == 3) {
                    return filter(plugin.catalog().ids(), args[2]);
                }
                if (args.length == 4) {
                    return filter(List.of("1", "5", "10", "64"), args[3]);
                }
                if (args.length == 5 && sub.equals("give")) {
                    return filter(List.of("physical", "virtual"), args[4]);
                }
            }
            default -> {
            }
        }
        return List.of();
    }

    private static List<String> onlineNames() {
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            names.add(player.getName());
        }
        return names;
    }

    private static List<String> filter(List<String> options, String prefix) {
        String needle = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(needle)) {
                matches.add(option);
            }
        }
        return matches;
    }
}
