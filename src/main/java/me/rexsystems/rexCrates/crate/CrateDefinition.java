package me.rexsystems.rexCrates.crate;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class CrateDefinition {

    public enum Animation {
        ROLL,
        INSTANT;

        static Animation parse(String value) {
            if (value != null && value.trim().equalsIgnoreCase("instant")) {
                return INSTANT;
            }
            return ROLL;
        }
    }

    public record OpenSettings(Animation animation,
                               String title,
                               int steps,
                               int closeDelayTicks,
                               String tickSound,
                               String winSound) {
    }

    public record PreviewSettings(boolean enabled, String title) {
    }

    public record HologramSettings(boolean enabled, double offsetY, List<String> lines) {
        public HologramSettings {
            lines = lines == null ? List.of() : List.copyOf(lines);
        }
    }

    public record ParticleSettings(boolean enabled, String type, int periodTicks, double radius) {
    }

    private final String id;
    private final boolean enabled;
    private final String displayName;
    private final ItemSpec key;
    private final OpenSettings open;
    private final PreviewSettings preview;
    private final HologramSettings hologram;
    private final ParticleSettings particles;
    private final boolean pushBack;
    private final List<Reward> rewards;
    private final WeightedPicker<Reward> picker;

    private CrateDefinition(String id, boolean enabled, String displayName, ItemSpec key, OpenSettings open,
                            PreviewSettings preview, HologramSettings hologram, ParticleSettings particles,
                            boolean pushBack, List<Reward> rewards) {
        this.id = id;
        this.enabled = enabled;
        this.displayName = displayName;
        this.key = key;
        this.open = open;
        this.preview = preview;
        this.hologram = hologram;
        this.particles = particles;
        this.pushBack = pushBack;
        this.rewards = List.copyOf(rewards);
        this.picker = new WeightedPicker<>(this.rewards, Reward::weight);
    }

    public static CrateDefinition parse(String id, ConfigurationSection section) {
        String displayName = section.getString("display-name", id);

        ConfigurationSection openSection = section.getConfigurationSection("open");
        OpenSettings open = new OpenSettings(
                Animation.parse(openSection == null ? "roll" : openSection.getString("animation", "roll")),
                openSection == null ? displayName : openSection.getString("title", displayName),
                clamp(openSection == null ? 30 : openSection.getInt("steps", 30), 8, 120),
                clamp(openSection == null ? 40 : openSection.getInt("close-delay-ticks", 40), 0, 200),
                openSection == null ? "UI_BUTTON_CLICK" : openSection.getString("tick-sound", "UI_BUTTON_CLICK"),
                openSection == null ? "ENTITY_PLAYER_LEVELUP" : openSection.getString("win-sound", "ENTITY_PLAYER_LEVELUP"));

        ConfigurationSection previewSection = section.getConfigurationSection("preview");
        PreviewSettings preview = new PreviewSettings(
                previewSection == null || previewSection.getBoolean("enabled", true),
                previewSection == null ? displayName : previewSection.getString("title", displayName));

        ConfigurationSection holoSection = section.getConfigurationSection("hologram");
        HologramSettings hologram = new HologramSettings(
                holoSection != null && holoSection.getBoolean("enabled", false),
                holoSection == null ? 1.6 : holoSection.getDouble("offset-y", 1.6),
                holoSection == null ? List.of(displayName) : holoSection.getStringList("lines"));

        ConfigurationSection particleSection = section.getConfigurationSection("particles");
        ParticleSettings particles = new ParticleSettings(
                particleSection != null && particleSection.getBoolean("enabled", false),
                particleSection == null ? "END_ROD" : particleSection.getString("type", "END_ROD"),
                clamp(particleSection == null ? 4 : particleSection.getInt("period-ticks", 4), 1, 100),
                particleSection == null ? 0.75 : particleSection.getDouble("radius", 0.75));

        List<Reward> rewards = new ArrayList<>();
        ConfigurationSection rewardSection = section.getConfigurationSection("rewards");
        if (rewardSection != null) {
            for (String rewardId : rewardSection.getKeys(false)) {
                ConfigurationSection child = rewardSection.getConfigurationSection(rewardId);
                if (child != null) {
                    rewards.add(Reward.parse(rewardId, child));
                }
            }
        }

        return new CrateDefinition(
                id,
                section.getBoolean("enabled", true),
                displayName,
                ItemSpec.parse(section.getConfigurationSection("key"), "TRIPWIRE_HOOK"),
                open,
                preview,
                hologram,
                particles,
                section.getBoolean("push-back", true),
                rewards);
    }

    public Reward roll(Random random) {
        return picker.pick(random);
    }

    public double chance(Reward reward) {
        return picker.percent(reward.weight());
    }

    public String chanceText(Reward reward) {
        double value = chance(reward);
        if (value >= 10.0 || value == 0.0) {
            return String.format(Locale.ROOT, "%.1f", value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    public boolean hasRewards() {
        return !picker.isEmpty();
    }

    public String id() {
        return id;
    }

    public boolean enabled() {
        return enabled;
    }

    public String displayName() {
        return displayName;
    }

    public ItemSpec key() {
        return key;
    }

    public OpenSettings open() {
        return open;
    }

    public PreviewSettings preview() {
        return preview;
    }

    public HologramSettings hologram() {
        return hologram;
    }

    public ParticleSettings particles() {
        return particles;
    }

    public boolean pushBack() {
        return pushBack;
    }

    public List<Reward> rewards() {
        return rewards;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
