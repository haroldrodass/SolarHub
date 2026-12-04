package dev.eychro.solarHub.config;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

public class ConfigManager {

    private final SolarHub plugin;
    private volatile FileConfiguration config;
    private File configFile;

    public ConfigManager(SolarHub plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        configFile = new File(plugin.getDataFolder(), "config.yml");
        if (!configFile.exists()) {
            plugin.saveResource("config.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(configFile);
    }

    public void reload() {
        load();
    }

    public void save() {
        if (config == null || configFile == null) {
            return;
        }
        try {
            config.save(configFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "No se pudo guardar config.yml", e);
        }
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public String getBrand() {
        return config.getString("brand", TextUtil.BRAND);
    }

    public String getLanguage() {
        return config.getString("language", "es");
    }

    public String getServerId() {
        return config.getString("server-id", "lobby-1");
    }

    public boolean isModuleEnabled(String moduleKey) {
        return config.getBoolean("modules." + moduleKey, true);
    }

    public String getJoinGamemode() {
        return config.getString("join.gamemode", "ADVENTURE");
    }

    public boolean isClearInventoryOnJoin() {
        return config.getBoolean("join.clear-inventory", true);
    }

    public boolean isHealOnJoin() {
        return config.getBoolean("join.heal", true);
    }

    public boolean isFeedOnJoin() {
        return config.getBoolean("join.feed", true);
    }

    public boolean isJoinTitleEnabled() {
        return config.getBoolean("join.title.enabled", true);
    }

    public String getJoinTitle() {
        return config.getString("join.title.title", TextUtil.BRAND);
    }

    public String getJoinSubtitle() {
        return config.getString("join.title.subtitle", "&7¡Bienvenido &f%player%!");
    }

    public int getJoinTitleFadeIn() {
        return Math.max(0, config.getInt("join.title.fade-in", 10));
    }

    public int getJoinTitleStay() {
        return Math.max(0, config.getInt("join.title.stay", 50));
    }

    public int getJoinTitleFadeOut() {
        return Math.max(0, config.getInt("join.title.fade-out", 15));
    }

    public boolean isJoinSoundEnabled() {
        return config.getBoolean("join.sound.enabled", true);
    }

    public String getJoinSoundName() {
        return config.getString("join.sound.name", "ENTITY_PLAYER_LEVELUP");
    }

    public float getJoinSoundVolume() {
        return (float) config.getDouble("join.sound.volume", 1.0);
    }

    public float getJoinSoundPitch() {
        return (float) config.getDouble("join.sound.pitch", 1.2);
    }

    public String getPermission(String key, String defaultPermission) {
        return config.getString("permissions." + key, defaultPermission);
    }

    public boolean hasPermission(CommandSender sender, String key, String defaultPermission) {
        String node = getPermission(key, defaultPermission);
        return node == null || node.isEmpty() || sender.hasPermission(node);
    }
}
