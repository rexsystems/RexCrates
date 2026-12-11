package me.rexsystems.rexCrates.open;

import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import me.rexsystems.rexCrates.crate.Reward;
import me.rexsystems.rexCrates.menu.MenuHolder;
import me.rexsystems.rexCrates.menu.MenuItems;
import me.rexsystems.rexCrates.util.Messages;
import me.rexsystems.rexCrates.util.SchedulerUtils;
import me.rexsystems.rexCrates.util.Sounds;
import me.rexsystems.rexCrates.util.TextParser;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A spinning roll in a 27 slot menu. The middle row scrolls to the left and slows down
 * until the reward that was already picked stops under the pointers.
 */
public final class RollSession extends MenuHolder {

    private static final int ROW_START = 9;
    private static final int CENTER = 13;
    private static final int TOP_POINTER = 4;
    private static final int BOTTOM_POINTER = 22;

    private final RexCrates plugin;
    private final CrateOpener opener;
    private final Player player;
    private final CrateDefinition crate;
    private final Reward winner;
    private final List<Reward> strip;
    private final Map<Reward, ItemStack> icons = new HashMap<>();
    private final AtomicBoolean rewarded = new AtomicBoolean(false);
    private final int steps;
    private int step;
    private boolean closedByPlugin;

    RollSession(RexCrates plugin, CrateOpener opener, Player player, CrateDefinition crate, Reward winner) {
        this.plugin = plugin;
        this.opener = opener;
        this.player = player;
        this.crate = crate;
        this.winner = winner;
        this.steps = crate.open().steps();
        this.strip = buildStrip(crate, winner, steps, ThreadLocalRandom.current());
        String title = Messages.rich(crate.open().title(), Map.of("crate", crate.displayName()));
        this.inventory = Bukkit.createInventory(this, 27, TextParser.parse(title));
    }

    static List<Reward> buildStrip(CrateDefinition crate, Reward winner, int steps, Random random) {
        List<Reward> strip = new ArrayList<>(steps + 9);
        for (int i = 0; i < steps + 9; i++) {
            Reward filler = crate.roll(random);
            strip.add(filler == null ? winner : filler);
        }
        strip.set(steps + 4, winner);
        return strip;
    }

    void start() {
        drawFrame(false);
        drawRow();
        player.openInventory(inventory);
        scheduleNext();
    }

    private void scheduleNext() {
        long delay = delayFor(step);
        SchedulerUtils.runForPlayerLater(plugin, player, this::advance, this::finishQuietly, delay);
    }

    /** Eases out: fast at the start, slow at the end. */
    private long delayFor(int current) {
        double progress = (double) current / Math.max(1, steps);
        return 1L + Math.round(9.0 * progress * progress * progress);
    }

    private void advance() {
        if (rewarded.get()) {
            return;
        }
        step++;
        drawRow();
        if (plugin.config().rainbowBorder()) {
            drawFrame(false);
        }
        Sounds.play(player, crate.open().tickSound(), 0.6f, 1.0f + (float) step / steps * 0.8f);
        if (step >= steps) {
            land();
            return;
        }
        scheduleNext();
    }

    private void land() {
        drawFrame(true);
        Sounds.play(player, crate.open().winSound(), 1.0f, 1.0f);
        reward();
        int closeDelay = crate.open().closeDelayTicks();
        if (closeDelay <= 0) {
            closeMenu();
            return;
        }
        SchedulerUtils.runForPlayerLater(plugin, player, this::closeMenu, null, closeDelay);
    }

    private void closeMenu() {
        if (player.getOpenInventory().getTopInventory().getHolder() == this) {
            closedByPlugin = true;
            player.closeInventory();
        }
        opener.forget(player.getUniqueId(), this);
    }

    /** The player closed the menu early. The reward is still theirs. */
    void onClosed() {
        if (closedByPlugin) {
            return;
        }
        reward();
        opener.forget(player.getUniqueId(), this);
    }

    /** The player left or the plugin is stopping. */
    void finishQuietly() {
        reward();
        opener.forget(player.getUniqueId(), this);
    }

    private void reward() {
        if (rewarded.compareAndSet(false, true)) {
            plugin.rewards().give(player, crate, winner);
        }
    }

    boolean isRewarded() {
        return rewarded.get();
    }

    private void drawRow() {
        for (int i = 0; i < 9; i++) {
            Reward reward = strip.get(Math.min(strip.size() - 1, step + i));
            inventory.setItem(ROW_START + i, icon(reward));
        }
    }

    private void drawFrame(boolean landed) {
        Material filler = plugin.config().guiFiller();
        Material pointer = plugin.config().guiPointer();
        boolean rainbow = plugin.config().rainbowBorder();
        for (int slot = 0; slot < 27; slot++) {
            if (slot >= ROW_START && slot < ROW_START + 9) {
                continue;
            }
            if (slot == TOP_POINTER || slot == BOTTOM_POINTER) {
                inventory.setItem(slot, MenuItems.blank(landed ? Material.LIME_STAINED_GLASS_PANE : pointer));
                continue;
            }
            if (landed) {
                inventory.setItem(slot, MenuItems.blank(Material.LIME_STAINED_GLASS_PANE));
            } else {
                inventory.setItem(slot, rainbow ? MenuItems.randomPane() : MenuItems.blank(filler));
            }
        }
        if (landed) {
            inventory.setItem(CENTER, icon(winner));
        }
    }

    private ItemStack icon(Reward reward) {
        return icons.computeIfAbsent(reward, value -> {
            ItemStack built = value.display().build();
            return built == null ? new ItemStack(Material.BARRIER) : built;
        }).clone();
    }
}
