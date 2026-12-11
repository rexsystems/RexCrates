package me.rexsystems.rexCrates.listener;

import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import me.rexsystems.rexCrates.key.KeyItems;
import me.rexsystems.rexCrates.menu.PreviewMenu;
import me.rexsystems.rexCrates.open.CrateOpener;
import me.rexsystems.rexCrates.placed.BlockPos;
import me.rexsystems.rexCrates.util.Messages;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.List;
import java.util.Map;

public final class CrateListener implements Listener {

    private final RexCrates plugin;

    public CrateListener(RexCrates plugin) {
        this.plugin = plugin;
    }

    // Runs even when a protection plugin cancelled the click, so crates work in spawn.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        String crateId = plugin.placed().crateAt(BlockPos.of(block));
        if (crateId == null) {
            return;
        }
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        CrateDefinition crate = plugin.catalog().find(crateId);
        if (crate == null) {
            plugin.messages().send(player, "unknown-crate", Map.of("id", crateId));
            return;
        }

        if (action == Action.LEFT_CLICK_BLOCK) {
            if (!plugin.config().leftClickPreview()) {
                return;
            }
            preview(player, crate);
            return;
        }

        if (!player.hasPermission("rexcrates.open")) {
            plugin.messages().send(player, "no-permission");
            return;
        }
        boolean quick = player.isSneaking() && plugin.config().sneakSkipsAnimation();
        plugin.opener().open(player, crate, CrateOpener.Source.KEY, block.getLocation().add(0.5, 0.5, 0.5), quick);
    }

    private void preview(Player player, CrateDefinition crate) {
        if (!player.hasPermission("rexcrates.preview")) {
            plugin.messages().send(player, "no-permission");
            return;
        }
        if (!crate.preview().enabled()) {
            plugin.messages().sendRaw(player, Messages.rich(plugin.config().raw("preview-disabled"),
                    Map.of("crate", crate.displayName())), Map.of());
            return;
        }
        PreviewMenu.open(plugin, player, crate, 0);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (plugin.placed().isCrate(BlockPos.of(event.getBlock()))) {
            event.setCancelled(true);
            plugin.messages().send(event.getPlayer(), "crate-protected");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        strip(event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        strip(event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (anyCrate(event.getBlocks())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (anyCrate(event.getBlocks())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlaceKey(BlockPlaceEvent event) {
        if (KeyItems.crateOf(plugin, event.getItemInHand()) != null) {
            event.setCancelled(true);
        }
    }

    private void strip(List<Block> blocks) {
        blocks.removeIf(block -> plugin.placed().isCrate(BlockPos.of(block)));
    }

    private boolean anyCrate(List<Block> blocks) {
        for (Block block : blocks) {
            if (plugin.placed().isCrate(BlockPos.of(block))) {
                return true;
            }
        }
        return false;
    }
}
