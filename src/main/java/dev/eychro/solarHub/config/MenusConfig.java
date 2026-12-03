package dev.eychro.solarHub.config;

import dev.eychro.solarHub.SolarHub;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class MenusConfig {

    private final SolarHub plugin;
    private FileConfiguration menusConfig;
    private FileConfiguration hotbarConfig;

    public MenusConfig(SolarHub plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        File menusFile = new File(plugin.getDataFolder(), "menus.yml");
        if (!menusFile.exists()) {
            plugin.saveResource("menus.yml", false);
        }
        menusConfig = YamlConfiguration.loadConfiguration(menusFile);

        File hotbarFile = new File(plugin.getDataFolder(), "hotbar.yml");
        if (!hotbarFile.exists()) {
            plugin.saveResource("hotbar.yml", false);
        }
        hotbarConfig = YamlConfiguration.loadConfiguration(hotbarFile);
    }

    public void reload() {
        load();
    }

    public FileConfiguration getMenusConfig() {
        return menusConfig;
    }

    public FileConfiguration getHotbarConfig() {
        return hotbarConfig;
    }
}
