package dev.eychro.solarHub.module.npc;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.hook.FancyNpcsHook;
import dev.eychro.solarHub.hook.HookManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class NpcManager implements Module {

    private static final String PREFIX = "solarhub_";

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final HookManager hookManager;
    private final Map<String, String> npcActions = new ConcurrentHashMap<>();
    private final Object fileWriteLock = new Object();

    private File dataFile;
    private FileConfiguration dataConfig;

    public NpcManager(SolarHub plugin, ConfigManager configManager, HookManager hookManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.hookManager = hookManager;
    }

    @Override
    public String getName() {
        return "NPCs";
    }

    @Override
    public void enable() {
        npcActions.clear();
        if (!isEnabled()) {
            return;
        }
        dataFile = new File(plugin.getDataFolder(), "data/npcs.yml");
        if (!dataFile.exists()) {
            dataConfig = new YamlConfiguration();
            return;
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection section = dataConfig.getConfigurationSection("npcs");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection npcSec = section.getConfigurationSection(id);
            if (npcSec == null) {
                continue;
            }
            String action = npcSec.getString("action", "");
            if (action != null && !action.isEmpty()) {
                npcActions.put(toInternalName(id), action);
            }
        }
    }

    @Override
    public void disable() {
        npcActions.clear();
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("npcs");
    }

    public boolean isAvailable() {
        return hookManager.isFancyNpcsEnabled();
    }

    public boolean spawnNpc(String id, UUID creatorId, EntityType type, Location location, String displayName, String action) {
        if (!isEnabled() || !isAvailable() || id == null || id.isEmpty() || location == null || location.getWorld() == null) {
            return false;
        }
        FancyNpcsHook hook = hookManager.getFancyNpcsHook();
        if (hook == null) {
            return false;
        }
        String internalName = toInternalName(id);
        boolean created = hook.createNpc(internalName, creatorId, location, displayName, type);
        if (created) {
            String resolvedAction = (action == null || action.isEmpty()) ? id : action;
            npcActions.put(internalName, resolvedAction);
            saveNpcAction(id, resolvedAction);
        }
        return created;
    }

    public boolean removeNpc(String id) {
        if (!isAvailable() || id == null || id.isEmpty()) {
            return false;
        }
        String key = id.toLowerCase(Locale.ROOT);
        String internalName = toInternalName(key);
        boolean removed = npcActions.remove(internalName) != null;

        FancyNpcsHook hook = hookManager.getFancyNpcsHook();
        if (hook != null && (hook.removeNpc(internalName) || hook.removeNpc(id))) {
            removed = true;
        }
        if (dataConfig != null && dataConfig.contains("npcs." + key)) {
            dataConfig.set("npcs." + key, null);
            saveFile();
            removed = true;
        }
        return removed;
    }

    public String getNpcAction(String npcName) {
        if (npcName == null || npcName.isEmpty()) {
            return null;
        }
        String lower = npcName.toLowerCase(Locale.ROOT);
        String action = npcActions.get(lower);
        if (action == null) {
            action = npcActions.get(toInternalName(lower));
        }
        return action;
    }

    private String toInternalName(String id) {
        String lower = id.toLowerCase(Locale.ROOT);
        return lower.startsWith(PREFIX) ? lower : PREFIX + lower;
    }

    private void saveNpcAction(String id, String action) {
        if (dataConfig == null) {
            dataConfig = new YamlConfiguration();
        }
        String path = "npcs." + id.toLowerCase(Locale.ROOT);
        dataConfig.set(path + ".action", action);
        saveFile();
    }

    private void saveFile() {
        if (dataFile == null) {
            dataFile = new File(plugin.getDataFolder(), "data/npcs.yml");
        }
        String serialized = dataConfig.saveToString();
        File target = dataFile;
        Runnable writeTask = () -> {
            synchronized (fileWriteLock) {
                try {
                    if (target.getParentFile() != null && !target.getParentFile().exists()) {
                        target.getParentFile().mkdirs();
                    }
                    Files.writeString(target.toPath(), serialized, StandardCharsets.UTF_8);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "No se pudo guardar data/npcs.yml", e);
                }
            }
        };
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, writeTask);
        } else {
            writeTask.run();
        }
    }
}
