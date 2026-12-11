package me.rexsystems.rexCrates.crate;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;

/**
 * One reward of a crate. The display item is what the preview and the roll show.
 */
public record Reward(String id,
                     double weight,
                     ItemSpec display,
                     List<ItemSpec> items,
                     List<String> commands,
                     boolean giveDisplay,
                     String message,
                     String broadcast,
                     boolean firework) {

    public Reward {
        items = items == null ? List.of() : List.copyOf(items);
        commands = commands == null ? List.of() : List.copyOf(commands);
        message = message == null ? "" : message;
        broadcast = broadcast == null ? "" : broadcast;
    }

    public static Reward parse(String id, ConfigurationSection section) {
        ItemSpec display = ItemSpec.parse(section.getConfigurationSection("display"), "CHEST");
        List<ItemSpec> items = new ArrayList<>();
        ConfigurationSection itemSection = section.getConfigurationSection("items");
        if (itemSection != null) {
            for (String key : itemSection.getKeys(false)) {
                ConfigurationSection child = itemSection.getConfigurationSection(key);
                if (child != null) {
                    items.add(ItemSpec.parse(child, "STONE"));
                }
            }
        }
        List<String> commands = section.getStringList("commands");
        boolean giveDisplay = section.getBoolean("give-display", items.isEmpty() && commands.isEmpty());
        return new Reward(
                id,
                section.getDouble("weight", 1.0),
                display,
                items,
                commands,
                giveDisplay,
                section.getString("message", ""),
                section.getString("broadcast", ""),
                section.getBoolean("firework", false));
    }
}
