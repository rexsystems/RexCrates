package me.rexsystems.rexCrates.open;

import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import me.rexsystems.rexCrates.crate.ItemSpec;
import me.rexsystems.rexCrates.crate.Reward;
import me.rexsystems.rexCrates.util.Messages;
import me.rexsystems.rexCrates.util.SchedulerUtils;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Hands a reward to a player. Call it on the player's own thread.
 */
public final class RewardGiver {

    private final RexCrates plugin;

    public RewardGiver(RexCrates plugin) {
        this.plugin = plugin;
    }

    public void give(Player player, CrateDefinition crate, Reward reward) {
        List<ItemStack> stacks = new ArrayList<>();
        if (reward.giveDisplay()) {
            stacks.addAll(reward.display().buildSplit());
        }
        for (ItemSpec spec : reward.items()) {
            stacks.addAll(spec.buildSplit());
        }
        if (!stacks.isEmpty()) {
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(stacks.toArray(new ItemStack[0]));
            for (ItemStack drop : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }

        if (!reward.commands().isEmpty()) {
            String name = player.getName();
            List<String> commands = new ArrayList<>();
            for (String command : reward.commands()) {
                String line = command
                        .replace("{player}", name)
                        .replace("%player%", name)
                        .replace("{uuid}", player.getUniqueId().toString())
                        .replace("{crate}", crate.id());
                commands.add(line.startsWith("/") ? line.substring(1) : line);
            }
            SchedulerUtils.runSync(plugin, () -> {
                for (String command : commands) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
                }
            });
        }

        Map<String, String> trusted = Map.of(
                "crate", crate.displayName(),
                "reward", rewardName(reward),
                "chance", crate.chanceText(reward));
        Map<String, String> plain = Map.of("player", player.getName());

        String personal = reward.message().isBlank() ? plugin.config().raw("reward") : reward.message();
        plugin.messages().sendRaw(player, Messages.rich(personal, trusted), plain);
        if (!reward.broadcast().isBlank()) {
            plugin.messages().broadcastRaw(Messages.rich(reward.broadcast(), trusted), plain);
        }
        if (reward.firework()) {
            launchFirework(player.getLocation());
        }
    }

    public static String rewardName(Reward reward) {
        String name = reward.display().name();
        if (!name.isBlank()) {
            return name;
        }
        String material = reward.display().material().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        int amount = reward.display().amount();
        return (amount > 1 ? amount + "x " : "") + material;
    }

    private void launchFirework(Location at) {
        if (at.getWorld() == null) {
            return;
        }
        Firework firework = at.getWorld().spawn(at.clone().add(0, 1, 0), Firework.class, spawned -> {
            FireworkMeta meta = spawned.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .with(FireworkEffect.Type.BALL_LARGE)
                    .withColor(Color.fromRGB(0xF75634), Color.ORANGE)
                    .withFade(Color.WHITE)
                    .trail(true)
                    .flicker(true)
                    .build());
            meta.setPower(0);
            spawned.setFireworkMeta(meta);
        });
        SchedulerUtils.runForEntityLater(plugin, firework, firework::detonate, 2L);
    }
}
