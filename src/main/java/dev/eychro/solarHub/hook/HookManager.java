package dev.eychro.solarHub.hook;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.core.HubManager;
import org.bukkit.Bukkit;

public class HookManager {

    private final SolarHub plugin;
    private final PlaceholderAPIHook placeholderAPIHook = new PlaceholderAPIHook();
    private final LuckPermsHook luckPermsHook = new LuckPermsHook();

    private DecentHologramsHook decentHologramsHook;
    private FancyNpcsHook fancyNpcsHook;
    private SolarHubExpansion papiExpansion;

    public HookManager(SolarHub plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        placeholderAPIHook.initialize();
        luckPermsHook.initialize();

        if (placeholderAPIHook.isEnabled()) {
            plugin.getLogger().info("Hook activado: PlaceholderAPI");
        }
        if (luckPermsHook.isEnabled()) {
            plugin.getLogger().info("Hook activado: LuckPerms");
        }

        if (Bukkit.getPluginManager().isPluginEnabled("DecentHolograms")) {
            this.decentHologramsHook = new DecentHologramsHook();
            plugin.getLogger().info("Hook activado: DecentHolograms");
        } else {
            this.decentHologramsHook = null;
            plugin.getLogger().warning("DecentHolograms no detectado (opcional/recomendado). Instálalo para usar los hologramas de SolarHub.");
        }

        if (Bukkit.getPluginManager().isPluginEnabled("FancyNpcs")) {
            this.fancyNpcsHook = new FancyNpcsHook();
            plugin.getLogger().info("Hook activado: FancyNpcs");
        } else {
            this.fancyNpcsHook = null;
            plugin.getLogger().warning("FancyNpcs no detectado (opcional/recomendado). Instálalo para usar los NPCs de SolarHub.");
        }
    }

    public PlaceholderAPIHook getPlaceholderAPIHook() {
        return placeholderAPIHook;
    }

    public LuckPermsHook getLuckPermsHook() {
        return luckPermsHook;
    }

    public boolean isDecentHologramsEnabled() {
        return decentHologramsHook != null;
    }

    public DecentHologramsHook getDecentHologramsHook() {
        return decentHologramsHook;
    }

    public boolean isFancyNpcsEnabled() {
        return fancyNpcsHook != null;
    }

    public FancyNpcsHook getFancyNpcsHook() {
        return fancyNpcsHook;
    }

    public void registerPlaceholderExpansion(HubManager hubManager) {
        if (placeholderAPIHook.isEnabled() && papiExpansion == null) {
            papiExpansion = new SolarHubExpansion(hubManager);
            if (papiExpansion.register()) {
                plugin.getLogger().info("Expansión PlaceholderAPI registrada: %solarhub_*%");
            }
        }
    }

    public void shutdown() {
        if (papiExpansion != null) {
            papiExpansion.unregister();
            papiExpansion = null;
        }
    }
}
