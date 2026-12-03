package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.core.HubManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginManager;

public class ListenerManager {

    private final SolarHub plugin;
    private final HubManager hubManager;

    public ListenerManager(SolarHub plugin, HubManager hubManager) {
        this.plugin = plugin;
        this.hubManager = hubManager;
    }

    public void registerAll() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new PlayerJoinQuitListener(hubManager), plugin);
        pm.registerEvents(new WorldProtectionListener(hubManager), plugin);
        pm.registerEvents(new HotbarListener(hubManager), plugin);
        pm.registerEvents(new MenuListener(), plugin);
        pm.registerEvents(new ChatListener(hubManager), plugin);
        pm.registerEvents(new DoubleJumpListener(hubManager), plugin);
        pm.registerEvents(new LaunchpadListener(hubManager), plugin);
        pm.registerEvents(new CommandProtectionListener(hubManager), plugin);
        if (hubManager.getHookManager().isFancyNpcsEnabled()) {
            pm.registerEvents(new NpcListener(hubManager), plugin);
        }
        pm.registerEvents(new ParkourListener(hubManager), plugin);
    }
}
