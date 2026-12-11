package me.rexsystems.rexCrates;

import me.rexsystems.rexCrates.command.CratesCommand;
import me.rexsystems.rexCrates.config.PluginConfig;
import me.rexsystems.rexCrates.crate.CrateCatalog;
import me.rexsystems.rexCrates.data.PlayerDataStore;
import me.rexsystems.rexCrates.display.HologramService;
import me.rexsystems.rexCrates.display.ParticleService;
import me.rexsystems.rexCrates.listener.CrateListener;
import me.rexsystems.rexCrates.listener.MenuListener;
import me.rexsystems.rexCrates.listener.WorldListener;
import me.rexsystems.rexCrates.open.CrateOpener;
import me.rexsystems.rexCrates.open.RewardGiver;
import me.rexsystems.rexCrates.placed.PlacedCrates;
import me.rexsystems.rexCrates.util.Messages;
import org.bukkit.command.PluginCommand;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

public final class RexCrates extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 36001;

    private PluginConfig pluginConfig;
    private Messages messages;
    private CrateCatalog catalog;
    private PlacedCrates placed;
    private PlayerDataStore data;
    private RewardGiver rewards;
    private CrateOpener opener;
    private HologramService holograms;
    private ParticleService particles;

    @Override
    public void onEnable() {
        this.pluginConfig = new PluginConfig(this);
        this.pluginConfig.load();
        this.messages = new Messages(this);
        this.catalog = new CrateCatalog(this);
        this.catalog.load();
        this.placed = new PlacedCrates(this);
        this.placed.load();
        this.data = new PlayerDataStore(this);
        this.data.load();
        this.data.startAutoSave(pluginConfig.saveIntervalSeconds());
        this.rewards = new RewardGiver(this);
        this.opener = new CrateOpener(this);
        this.holograms = new HologramService(this);
        this.particles = new ParticleService(this);

        getServer().getPluginManager().registerEvents(new CrateListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new WorldListener(this), this);

        CratesCommand command = new CratesCommand(this);
        PluginCommand pluginCommand = getCommand("rexcrates");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        holograms.spawnAll();
        particles.startAll();

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new me.rexsystems.rexCrates.papi.RexCratesPlaceholders(this).register();
            getLogger().info("PlaceholderAPI expansion registered.");
        }

        new Metrics(this, BSTATS_PLUGIN_ID);
        getLogger().info("RexCrates enabled.");
    }

    @Override
    public void onDisable() {
        if (opener != null) {
            opener.finishAll();
        }
        if (particles != null) {
            particles.stopAll();
        }
        if (holograms != null) {
            holograms.shutdown();
        }
        if (data != null) {
            data.stopAutoSave();
            data.saveNow();
        }
        if (placed != null) {
            placed.saveNow();
        }
        getLogger().info("RexCrates disabled.");
    }

    public void reloadPlugin() {
        pluginConfig.load();
        catalog.load();
        data.startAutoSave(pluginConfig.saveIntervalSeconds());
        holograms.refreshAll();
        particles.restartAll();
    }

    public PluginConfig config() {
        return pluginConfig;
    }

    public Messages messages() {
        return messages;
    }

    public CrateCatalog catalog() {
        return catalog;
    }

    public PlacedCrates placed() {
        return placed;
    }

    public PlayerDataStore data() {
        return data;
    }

    public RewardGiver rewards() {
        return rewards;
    }

    public CrateOpener opener() {
        return opener;
    }

    public HologramService holograms() {
        return holograms;
    }

    public ParticleService particles() {
        return particles;
    }
}
