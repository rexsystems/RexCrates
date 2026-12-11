package me.rexsystems.rexCrates.key;

import me.rexsystems.rexCrates.Keys;
import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Physical keys. A key is any item that carries the crate id in its data, so renaming it keeps it working.
 */
public final class KeyItems {

    private KeyItems() {
    }

    public static ItemStack create(RexCrates plugin, CrateDefinition crate, int amount) {
        ItemStack stack = crate.key().build();
        if (stack == null) {
            stack = new ItemStack(Material.TRIPWIRE_HOOK);
        }
        stack.setAmount(Math.max(1, Math.min(amount, stack.getMaxStackSize())));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(Keys.key(plugin), PersistentDataType.STRING, crate.id().toLowerCase(java.util.Locale.ROOT));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /** The crate id of a key item, or null when it is not a key. */
    public static String crateOf(RexCrates plugin, ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        return meta.getPersistentDataContainer().get(Keys.key(plugin), PersistentDataType.STRING);
    }

    public static boolean isKeyFor(RexCrates plugin, ItemStack stack, CrateDefinition crate) {
        String id = crateOf(plugin, stack);
        return id != null && id.equalsIgnoreCase(crate.id());
    }
}
