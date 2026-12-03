package dev.eychro.solarHub.service;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.model.HubPlayer;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Level;

public class YamlStorageService implements StorageService {

    private final SolarHub plugin;
    private File playersDir;

    public YamlStorageService(SolarHub plugin) {
        this.plugin = plugin;
    }

    @Override
    public void initialize() {
        this.playersDir = new File(plugin.getDataFolder(), "data/players");
        if (!playersDir.exists()) {
            playersDir.mkdirs();
        }
    }

    @Override
    public void shutdown() {
        // Nothing to close for file-based YAML storage
    }

    @Override
    public void saveString(UUID uuid, String key, String value) {
        File file = getPlayerFile(uuid);
        YamlConfiguration config = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
        config.set(key, value);
        saveYaml(file, config);
    }

    @Override
    public String loadString(UUID uuid, String key) {
        File file = getPlayerFile(uuid);
        if (!file.exists()) {
            return null;
        }
        return YamlConfiguration.loadConfiguration(file).getString(key);
    }

    public HubPlayer loadPlayer(UUID uuid) {
        HubPlayer hubPlayer = new HubPlayer(uuid);
        File file = getPlayerFile(uuid);
        if (!file.exists()) {
            return hubPlayer;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        String language = config.getString("language");
        if (language != null && !language.isEmpty()) {
            hubPlayer.setLanguage(language.toLowerCase(Locale.ROOT));
        }

        String visName = config.getString("visibility");
        if (visName != null && !visName.isEmpty()) {
            try {
                hubPlayer.setVisibilityMode(HubPlayer.VisibilityMode.valueOf(visName.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
            }
        }

        hubPlayer.setDoubleJumpEnabled(config.getBoolean("double-jump", true));
        hubPlayer.setFlying(config.getBoolean("flying", false));
        hubPlayer.setActiveParticleId(emptyToNull(config.getString("cosmetics.particle")));
        hubPlayer.setActiveHatId(emptyToNull(config.getString("cosmetics.hat")));
        hubPlayer.setActivePetId(emptyToNull(config.getString("cosmetics.pet")));
        hubPlayer.setActiveSuitId(emptyToNull(config.getString("cosmetics.suit")));

        org.bukkit.configuration.ConfigurationSection petNamesSec = config.getConfigurationSection("cosmetics.pet-names");
        if (petNamesSec != null) {
            for (String petId : petNamesSec.getKeys(false)) {
                String savedName = emptyToNull(petNamesSec.getString(petId));
                if (savedName != null) {
                    hubPlayer.setPetName(petId, savedName);
                }
            }
        }
        // Compatibilidad con formato anterior (cosmetics.pet-name)
        String legacyPetName = emptyToNull(config.getString("cosmetics.pet-name"));
        if (legacyPetName != null && hubPlayer.getActivePetId() != null && hubPlayer.getPetName(hubPlayer.getActivePetId()) == null) {
            hubPlayer.setPetName(hubPlayer.getActivePetId(), legacyPetName);
        }
        return hubPlayer;
    }

    public void savePlayerAsync(HubPlayer hubPlayer) {
        if (hubPlayer == null) {
            return;
        }
        YamlConfiguration snapshot = buildYaml(hubPlayer);
        File file = getPlayerFile(hubPlayer.getUuid());
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> saveYaml(file, snapshot));
        } else {
            saveYaml(file, snapshot);
        }
    }

    public void savePlayerSync(HubPlayer hubPlayer) {
        if (hubPlayer == null) {
            return;
        }
        saveYaml(getPlayerFile(hubPlayer.getUuid()), buildYaml(hubPlayer));
    }

    private YamlConfiguration buildYaml(HubPlayer hubPlayer) {
        YamlConfiguration config = new YamlConfiguration();
        config.set("language", hubPlayer.getLanguage());
        config.set("visibility", hubPlayer.getVisibilityMode().name());
        config.set("double-jump", hubPlayer.isDoubleJumpEnabled());
        config.set("flying", hubPlayer.isFlying());
        config.set("cosmetics.particle", hubPlayer.getActiveParticleId());
        config.set("cosmetics.hat", hubPlayer.getActiveHatId());
        config.set("cosmetics.pet", hubPlayer.getActivePetId());
        config.set("cosmetics.suit", hubPlayer.getActiveSuitId());
        config.set("cosmetics.pet-name", null);
        for (java.util.Map.Entry<String, String> entry : hubPlayer.getPetNames().entrySet()) {
            config.set("cosmetics.pet-names." + entry.getKey(), entry.getValue());
        }
        return config;
    }

    private File getPlayerFile(UUID uuid) {
        if (playersDir == null) {
            initialize();
        }
        return new File(playersDir, uuid.toString() + ".yml");
    }

    private synchronized void saveYaml(File file, YamlConfiguration config) {
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "No se pudo guardar los datos del jugador " + file.getName(), e);
        }
    }

    private String emptyToNull(String value) {
        return (value == null || value.isEmpty()) ? null : value;
    }
}
