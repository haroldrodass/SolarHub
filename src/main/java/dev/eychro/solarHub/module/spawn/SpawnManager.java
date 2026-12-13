package dev.eychro.solarHub.module.spawn;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.util.LocationUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class SpawnManager implements Module {

    private final ConfigManager configManager;
    private Location spawnLocation;
    private boolean teleportOnVoid;
    private double voidYLevel;

    public SpawnManager(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @Override
    public String getName() {
        return "Spawn";
    }

    @Override
    public void enable() {
        this.teleportOnVoid = configManager.getConfig().getBoolean("spawn.teleport-on-void", true);
        this.voidYLevel = configManager.getConfig().getDouble("spawn.void-y-level", 0.0);
        if (!isEnabled()) {
            this.spawnLocation = null;
            return;
        }
        ConfigurationSection section = configManager.getConfig().getConfigurationSection("spawn.location");
        this.spawnLocation = LocationUtil.fromSection(section);

        applyWorldRules();
    }

    @Override
    public void disable() {
        this.spawnLocation = null;
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("spawn");
    }

    public Location getSpawnLocation() {
        if (spawnLocation == null) {
            ConfigurationSection section = configManager.getConfig().getConfigurationSection("spawn.location");
            spawnLocation = LocationUtil.fromSection(section);
        }
        return spawnLocation != null ? spawnLocation.clone() : null;
    }

    public void setSpawnLocation(Location location) {
        this.spawnLocation = location.clone();
        ConfigurationSection section = configManager.getConfig().getConfigurationSection("spawn.location");
        if (section == null) {
            section = configManager.getConfig().createSection("spawn.location");
        }
        LocationUtil.toSection(section, location);
        configManager.save();
    }

    public boolean teleportToSpawn(Player player) {
        Location target = getSpawnLocation();
        if (target == null) {
            return false;
        }
        player.setFallDistance(0.0f);
        player.teleportAsync(target);
        return true;
    }

    public java.util.concurrent.CompletableFuture<Boolean> teleportToSpawnAsync(Player player) {
        Location target = getSpawnLocation();
        if (target == null) {
            return java.util.concurrent.CompletableFuture.completedFuture(false);
        }
        player.setFallDistance(0.0f);
        return player.teleportAsync(target);
    }

    public boolean isTeleportOnVoidEnabled() {
        return isEnabled() && teleportOnVoid;
    }

    public double getVoidYLevel() {
        return voidYLevel;
    }

    private void applyWorldRules() {
        if (!configManager.isModuleEnabled("world-protection")) {
            return;
        }
        boolean lockTime = configManager.getConfig().getBoolean("world-protection.lock-time", true);
        long timeValue = configManager.getConfig().getLong("world-protection.time-value", 6000L);
        boolean disableWeather = configManager.getConfig().getBoolean("world-protection.disable-weather-change", true);

        java.util.List<World> targetWorlds = (spawnLocation != null && spawnLocation.getWorld() != null)
                ? java.util.List.of(spawnLocation.getWorld())
                : Bukkit.getWorlds();

        for (World world : targetWorlds) {
            if (lockTime) {
                world.setGameRule(GameRules.ADVANCE_TIME, false);
                if (world.getEnvironment() == World.Environment.NORMAL) {
                    world.setTime(timeValue);
                }
            }
            if (disableWeather) {
                world.setGameRule(GameRules.ADVANCE_WEATHER, false);
                world.setStorm(false);
                world.setThundering(false);
            }
        }
    }
}
