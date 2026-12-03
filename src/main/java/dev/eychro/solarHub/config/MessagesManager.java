package dev.eychro.solarHub.config;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.service.PlayerDataService;
import dev.eychro.solarHub.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MessagesManager {

    private static final List<String> DEFAULT_LANGS = List.of("es", "en", "pt", "fr");

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final PlayerDataService playerDataService;

    private volatile FileConfiguration defaultMessages;
    private volatile FileConfiguration activeMessages;
    private volatile Map<String, FileConfiguration> languages = Map.of();

    public MessagesManager(SolarHub plugin, ConfigManager configManager, PlayerDataService playerDataService) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.playerDataService = playerDataService;
        load();
    }

    public void load() {
        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        FileConfiguration loadedDefault = YamlConfiguration.loadConfiguration(messagesFile);

        for (String code : DEFAULT_LANGS) {
            saveDefaultLang(code);
        }

        Map<String, FileConfiguration> loadedLanguages = new LinkedHashMap<>();
        File langDir = new File(plugin.getDataFolder(), "lang");
        if (langDir.exists() && langDir.isDirectory()) {
            File[] files = langDir.listFiles((dir, name) -> name.startsWith("messages_") && name.endsWith(".yml"));
            if (files != null) {
                for (File f : files) {
                    String code = f.getName()
                            .substring("messages_".length(), f.getName().length() - ".yml".length())
                            .toLowerCase(Locale.ROOT);
                    loadedLanguages.put(code, YamlConfiguration.loadConfiguration(f));
                }
            }
        }

        Map<String, FileConfiguration> snapshot = Collections.unmodifiableMap(loadedLanguages);
        String globalLang = configManager.getLanguage();
        FileConfiguration loadedActive = (globalLang != null && !globalLang.isEmpty())
                ? snapshot.getOrDefault(globalLang.toLowerCase(Locale.ROOT), loadedDefault)
                : loadedDefault;

        this.defaultMessages = loadedDefault;
        this.languages = snapshot;
        this.activeMessages = loadedActive;
    }

    private void saveDefaultLang(String code) {
        String resourcePath = "lang/messages_" + code + ".yml";
        File target = new File(plugin.getDataFolder(), resourcePath);
        if (!target.exists() && plugin.getResource(resourcePath) != null) {
            plugin.saveResource(resourcePath, false);
        }
    }

    public void reload() {
        load();
    }

    public List<String> getAvailableLanguages() {
        Map<String, FileConfiguration> snapshot = this.languages;
        if (snapshot.isEmpty()) {
            return DEFAULT_LANGS;
        }
        return List.copyOf(snapshot.keySet());
    }

    public String getEffectiveLanguage(Player player) {
        if (player != null && playerDataService != null) {
            HubPlayer hubPlayer = playerDataService.get(player.getUniqueId());
            if (hubPlayer != null && hubPlayer.getLanguage() != null) {
                String playerCode = hubPlayer.getLanguage().toLowerCase(Locale.ROOT);
                if (this.languages.containsKey(playerCode)) {
                    return playerCode;
                }
            }
        }
        return configManager.getLanguage();
    }

    private FileConfiguration resolveConfig(Player player) {
        if (player != null && playerDataService != null) {
            HubPlayer hubPlayer = playerDataService.get(player.getUniqueId());
            if (hubPlayer != null && hubPlayer.getLanguage() != null) {
                FileConfiguration playerLang = this.languages.get(hubPlayer.getLanguage().toLowerCase(Locale.ROOT));
                if (playerLang != null) {
                    return playerLang;
                }
            }
        }
        FileConfiguration active = this.activeMessages;
        return active != null ? active : this.defaultMessages;
    }

    public String getPrefix() {
        return getPrefix(null);
    }

    public String getPrefix(Player player) {
        return getRaw(player, "prefix", TextUtil.BRAND + " &8» &7");
    }

    public String getRaw(String path, String def) {
        return getRaw(null, path, def);
    }

    public String getRaw(Player player, String path, String def) {
        FileConfiguration target = resolveConfig(player);
        if (target != null && target.contains(path)) {
            return target.getString(path, def);
        }
        if (activeMessages != null && activeMessages.contains(path)) {
            return activeMessages.getString(path, def);
        }
        if (defaultMessages != null && defaultMessages.contains(path)) {
            return defaultMessages.getString(path, def);
        }
        return def;
    }

    public List<String> getRawList(String path, List<String> def) {
        return getRawList(null, path, def);
    }

    public List<String> getRawList(Player player, String path, List<String> def) {
        FileConfiguration target = resolveConfig(player);
        if (target != null && target.isList(path)) {
            return target.getStringList(path);
        }
        if (activeMessages != null && activeMessages.isList(path)) {
            return activeMessages.getStringList(path);
        }
        if (defaultMessages != null && defaultMessages.isList(path)) {
            return defaultMessages.getStringList(path);
        }
        return def;
    }

    public Component get(Player player, String path, String def) {
        String raw = getRaw(player, path, def);
        if (raw == null) {
            return Component.empty();
        }
        return TextUtil.format(player, raw.replace("%prefix%", getPrefix(player)));
    }

    public Component get(String path, String def) {
        return get(null, path, def);
    }

    public FileConfiguration getConfig() {
        return activeMessages != null ? activeMessages : defaultMessages;
    }
}
