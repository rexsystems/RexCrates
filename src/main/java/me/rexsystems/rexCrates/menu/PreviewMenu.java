package me.rexsystems.rexCrates.menu;

import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import me.rexsystems.rexCrates.crate.ItemSpec;
import me.rexsystems.rexCrates.crate.Reward;
import me.rexsystems.rexCrates.util.Messages;
import me.rexsystems.rexCrates.util.SchedulerUtils;
import me.rexsystems.rexCrates.util.TextParser;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shows every reward of a crate with its chance. More than 54 rewards spread over pages of 45.
 */
public final class PreviewMenu extends MenuHolder {

    private static final int PAGE_SIZE = 45;

    private final RexCrates plugin;
    private final CrateDefinition crate;
    private final int page;
    private final int pages;
    private final boolean paged;

    private PreviewMenu(RexCrates plugin, CrateDefinition crate, int page) {
        this.plugin = plugin;
        this.crate = crate;
        List<Reward> rewards = crate.rewards();
        this.paged = rewards.size() > 54;
        this.pages = paged ? (rewards.size() + PAGE_SIZE - 1) / PAGE_SIZE : 1;
        this.page = Math.max(0, Math.min(page, pages - 1));
        build();
    }

    public static void open(RexCrates plugin, Player player, CrateDefinition crate, int page) {
        PreviewMenu menu = new PreviewMenu(plugin, crate, page);
        player.openInventory(menu.getInventory());
    }

    private void build() {
        List<Reward> rewards = crate.rewards();
        int size;
        if (paged) {
            size = 54;
        } else {
            int rows = Math.max(1, (rewards.size() + 8) / 9);
            size = Math.min(6, rows) * 9;
        }
        String title = Messages.rich(crate.preview().title(), Map.of(
                "crate", crate.displayName(),
                "page", Integer.toString(page + 1),
                "pages", Integer.toString(pages)));
        this.inventory = Bukkit.createInventory(this, size, TextParser.parse(title));

        int start = paged ? page * PAGE_SIZE : 0;
        int end = paged ? Math.min(rewards.size(), start + PAGE_SIZE) : rewards.size();
        int slot = 0;
        for (int i = start; i < end; i++) {
            ItemStack icon = icon(rewards.get(i));
            if (icon != null) {
                inventory.setItem(slot, icon);
            }
            slot++;
        }

        if (paged) {
            ItemStack filler = MenuItems.blank(plugin.config().guiFiller());
            for (int i = 45; i < 54; i++) {
                inventory.setItem(i, filler);
            }
            if (page > 0) {
                inventory.setItem(45, MenuItems.named(plugin.config().previewPrevious(), plugin.config().raw("preview-previous")));
            }
            if (page < pages - 1) {
                inventory.setItem(53, MenuItems.named(plugin.config().previewNext(), plugin.config().raw("preview-next")));
            }
            inventory.setItem(49, MenuItems.named(Material.PAPER, Messages.rich(plugin.config().raw("preview-page"), Map.of(
                    "page", Integer.toString(page + 1),
                    "pages", Integer.toString(pages)))));
        }
    }

    private ItemStack icon(Reward reward) {
        ItemStack stack = reward.display().build();
        if (stack == null) {
            stack = new ItemStack(Material.BARRIER);
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        Map<String, String> tokens = Map.of(
                "chance", crate.chanceText(reward),
                "weight", trim(reward.weight()));
        for (String line : plugin.config().previewChanceLines()) {
            lore.add(ItemSpec.text(Messages.rich(line, tokens)));
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    @Override
    public void onClick(Player player, int rawSlot) {
        if (!paged) {
            return;
        }
        int target;
        if (rawSlot == 45 && page > 0) {
            target = page - 1;
        } else if (rawSlot == 53 && page < pages - 1) {
            target = page + 1;
        } else {
            return;
        }
        // Opened on the next tick, not inside the click event.
        SchedulerUtils.runForPlayer(plugin, player, () -> open(plugin, player, crate, target));
    }

    private static String trim(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }
}
