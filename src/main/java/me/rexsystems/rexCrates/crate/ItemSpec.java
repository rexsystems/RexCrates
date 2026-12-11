package me.rexsystems.rexCrates.crate;

import me.rexsystems.rexCrates.util.TextParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * An item as written in crates.yml.
 */
public record ItemSpec(String material,
                       int amount,
                       String name,
                       List<String> lore,
                       boolean glow,
                       int customModelData,
                       Map<String, Integer> enchantments,
                       boolean hideFlags) {

    public ItemSpec {
        material = material == null ? "STONE" : material;
        amount = Math.max(1, amount);
        name = name == null ? "" : name;
        lore = lore == null ? List.of() : List.copyOf(lore);
        enchantments = enchantments == null ? Map.of() : Map.copyOf(enchantments);
    }

    public static ItemSpec parse(ConfigurationSection section, String fallbackMaterial) {
        if (section == null) {
            return new ItemSpec(fallbackMaterial, 1, "", List.of(), false, 0, Map.of(), false);
        }
        Map<String, Integer> enchants = new LinkedHashMap<>();
        ConfigurationSection enchantSection = section.getConfigurationSection("enchantments");
        if (enchantSection != null) {
            for (String key : enchantSection.getKeys(false)) {
                enchants.put(key, Math.max(1, enchantSection.getInt(key, 1)));
            }
        }
        return new ItemSpec(
                section.getString("material", fallbackMaterial),
                section.getInt("amount", 1),
                section.getString("name", ""),
                section.getStringList("lore"),
                section.getBoolean("glow", false),
                section.getInt("custom-model-data", 0),
                enchants,
                section.getBoolean("hide-flags", false));
    }

    public Material resolveMaterial() {
        Material resolved = Material.matchMaterial(material.trim());
        if (resolved == null || !resolved.isItem() || resolved.isAir()) {
            return null;
        }
        return resolved;
    }

    /**
     * Builds one stack with the configured amount. The amount may go above the max stack size;
     * {@link #buildSplit()} splits it for giving.
     */
    public ItemStack build() {
        Material resolved = resolveMaterial();
        if (resolved == null) {
            return null;
        }
        ItemStack stack = new ItemStack(resolved, Math.min(amount, Math.max(1, resolved.getMaxStackSize())));
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        if (!name.isBlank()) {
            meta.displayName(text(name));
        }
        if (!lore.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            for (String line : lore) {
                lines.add(text(line));
            }
            meta.lore(lines);
        }
        if (customModelData > 0) {
            meta.setCustomModelData(customModelData);
        }
        for (Map.Entry<String, Integer> entry : enchantments.entrySet()) {
            Enchantment enchantment = enchantment(entry.getKey());
            if (enchantment != null) {
                meta.addEnchant(enchantment, entry.getValue(), true);
            }
        }
        if (glow) {
            meta.setEnchantmentGlintOverride(true);
        }
        if (hideFlags) {
            meta.addItemFlags(ItemFlag.values());
        }
        stack.setItemMeta(meta);
        return stack;
    }

    public List<ItemStack> buildSplit() {
        List<ItemStack> stacks = new ArrayList<>();
        ItemStack base = build();
        if (base == null) {
            return stacks;
        }
        int max = Math.max(1, base.getMaxStackSize());
        int left = amount;
        while (left > 0) {
            ItemStack part = base.clone();
            int give = Math.min(max, left);
            part.setAmount(give);
            stacks.add(part);
            left -= give;
        }
        return stacks;
    }

    public static Component text(String raw) {
        return TextParser.parse(raw).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private static Enchantment enchantment(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String key = name.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        NamespacedKey namespaced = key.contains(":") ? NamespacedKey.fromString(key) : NamespacedKey.minecraft(key);
        if (namespaced == null) {
            return null;
        }
        return Registry.ENCHANTMENT.get(namespaced);
    }
}
