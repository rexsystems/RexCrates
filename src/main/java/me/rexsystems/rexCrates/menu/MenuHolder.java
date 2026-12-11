package me.rexsystems.rexCrates.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/**
 * Base for the plugin's menus. Clicks and drags in any MenuHolder inventory are cancelled.
 */
public abstract class MenuHolder implements InventoryHolder {

    protected Inventory inventory;

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    /** Called with the raw slot of a click in the top inventory. */
    public void onClick(org.bukkit.entity.Player player, int rawSlot) {
    }
}
