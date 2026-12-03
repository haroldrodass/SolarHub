package dev.eychro.solarHub.module.hologram;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.hook.DecentHologramsHook;
import dev.eychro.solarHub.hook.HookManager;
import org.bukkit.Location;

import java.util.List;
import java.util.Locale;

public class HologramManager implements Module {

    private static final String PREFIX = "solarhub_";

    private final ConfigManager configManager;
    private final HookManager hookManager;

    public HologramManager(ConfigManager configManager, HookManager hookManager) {
        this.configManager = configManager;
        this.hookManager = hookManager;
    }

    @Override
    public String getName() {
        return "Holograms";
    }

    @Override
    public void enable() {
        // Holograms are persisted and managed by DecentHolograms
    }

    @Override
    public void disable() {
        // DecentHolograms manages its own lifecycle
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("holograms");
    }

    public boolean isAvailable() {
        return hookManager.isDecentHologramsEnabled();
    }

    public boolean createHologram(String id, Location location, List<String> lines) {
        if (!isEnabled() || !isAvailable() || id == null || id.isEmpty() || location == null || location.getWorld() == null) {
            return false;
        }
        DecentHologramsHook hook = hookManager.getDecentHologramsHook();
        return hook != null && hook.createHologram(toInternalName(id), location, lines);
    }

    public boolean removeHologram(String id) {
        if (!isAvailable() || id == null || id.isEmpty()) {
            return false;
        }
        DecentHologramsHook hook = hookManager.getDecentHologramsHook();
        if (hook == null) {
            return false;
        }
        return hook.removeHologram(toInternalName(id)) || hook.removeHologram(id);
    }

    private String toInternalName(String id) {
        String lower = id.toLowerCase(Locale.ROOT);
        return lower.startsWith(PREFIX) ? lower : PREFIX + lower;
    }
}
