package dev.eychro.solarHub;

import dev.eychro.solarHub.core.HubManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class SolarHub extends JavaPlugin {

    private HubManager hubManager;

    @Override
    public void onEnable() {
        this.hubManager = new HubManager(this);
        this.hubManager.initialize();
    }

    @Override
    public void onDisable() {
        if (this.hubManager != null) {
            this.hubManager.shutdown();
        }
    }

    public HubManager getHubManager() {
        return hubManager;
    }
}
