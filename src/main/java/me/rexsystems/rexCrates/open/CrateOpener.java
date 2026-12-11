package me.rexsystems.rexCrates.open;

import me.rexsystems.rexCrates.RexCrates;
import me.rexsystems.rexCrates.crate.CrateDefinition;
import me.rexsystems.rexCrates.crate.Reward;
import me.rexsystems.rexCrates.key.KeyItems;
import me.rexsystems.rexCrates.util.Sounds;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Takes a key, picks the reward and runs the animation. Call it on the player's own thread.
 */
public final class CrateOpener {

    public enum Source {
        /** A key from the player's hand or their virtual keys. */
        KEY,
        /** An admin command. No key is taken. */
        FORCED
    }

    private final RexCrates plugin;
    private final Map<UUID, RollSession> sessions = new ConcurrentHashMap<>();

    public CrateOpener(RexCrates plugin) {
        this.plugin = plugin;
    }

    public boolean isOpening(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    /**
     * @param crateLocation the crate block's center, used for the push back. May be null.
     * @param quick         skip the animation
     */
    public boolean open(Player player, CrateDefinition crate, Source source, Location crateLocation, boolean quick) {
        Map<String, String> trusted = Map.of("crate", crate.displayName());
        if (!crate.enabled()) {
            plugin.messages().sendRaw(player, rich("crate-disabled", trusted), Map.of());
            return false;
        }
        if (!crate.hasRewards()) {
            plugin.messages().sendRaw(player, rich("no-rewards", trusted), Map.of());
            return false;
        }
        if (isOpening(player)) {
            plugin.messages().send(player, "already-opening");
            return false;
        }
        if (plugin.config().requireFreeSlot() && player.getInventory().firstEmpty() == -1) {
            plugin.messages().send(player, "inventory-full");
            return false;
        }
        if (source == Source.KEY && !takeKey(player, crate)) {
            noKey(player, crate, crateLocation);
            return false;
        }

        Reward reward = crate.roll(ThreadLocalRandom.current());
        plugin.data().countOpen(player.getUniqueId(), crate.id());

        boolean instant = quick || crate.open().animation() == CrateDefinition.Animation.INSTANT;
        if (instant) {
            Sounds.play(player, crate.open().winSound(), 1.0f, 1.0f);
            plugin.rewards().give(player, crate, reward);
            return true;
        }
        RollSession session = new RollSession(plugin, this, player, crate, reward);
        sessions.put(player.getUniqueId(), session);
        session.start();
        return true;
    }

    private boolean takeKey(Player player, CrateDefinition crate) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (KeyItems.isKeyFor(plugin, hand, crate)) {
            hand.setAmount(hand.getAmount() - 1);
            player.getInventory().setItemInMainHand(hand.getAmount() <= 0 ? null : hand);
            return true;
        }
        return plugin.config().useVirtualKeys() && plugin.data().useKey(player.getUniqueId(), crate.id());
    }

    private void noKey(Player player, CrateDefinition crate, Location crateLocation) {
        plugin.messages().sendRaw(player, rich("no-key", Map.of("crate", crate.displayName())), Map.of());
        String action = plugin.config().noKeyAction();
        if (action.equals("preview") && crate.preview().enabled()) {
            me.rexsystems.rexCrates.menu.PreviewMenu.open(plugin, player, crate, 0);
            return;
        }
        if (action.equals("push") && crate.pushBack() && crateLocation != null
                && crateLocation.getWorld() == player.getWorld()) {
            double strength = plugin.config().pushBackStrength();
            if (strength <= 0.0) {
                return;
            }
            Vector away = player.getLocation().toVector().subtract(crateLocation.toVector());
            away.setY(0);
            if (away.lengthSquared() < 1.0E-4) {
                away = player.getLocation().getDirection().multiply(-1).setY(0);
            }
            if (away.lengthSquared() < 1.0E-4) {
                return;
            }
            player.setVelocity(away.normalize().multiply(strength).setY(0.35));
        }
    }

    void forget(UUID player, RollSession session) {
        sessions.remove(player, session);
    }

    public void onMenuClosed(Player player, RollSession session) {
        session.onClosed();
    }

    /** Gives every reward that is still rolling. Used on shutdown. */
    public void finishAll() {
        for (RollSession session : new ArrayList<>(sessions.values())) {
            try {
                session.finishQuietly();
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("Could not finish a crate opening on shutdown: " + failure.getMessage());
            }
        }
        sessions.clear();
    }

    private String rich(String path, Map<String, String> trusted) {
        return me.rexsystems.rexCrates.util.Messages.rich(plugin.config().raw(path), trusted);
    }
}
