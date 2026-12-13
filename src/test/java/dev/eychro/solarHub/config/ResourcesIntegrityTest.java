package dev.eychro.solarHub.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourcesIntegrityTest {

    @Test
    void coreYamlFilesParseCleanlyAndHaveExpectedDefaults() {
        YamlConfiguration config = loadYaml("config.yml");
        assertTrue(config.contains("world-protection.disabled-worlds"));
        assertTrue(config.getBoolean("world-protection.disable-interact"));
        assertTrue(config.getBoolean("world-protection.disable-mob-spawning"));
        assertTrue(config.getLong("gadgets.grapple.cooldown-ms") > 0L);
        assertTrue(config.contains("queue.allowed-servers"));

        YamlConfiguration scoreboard = loadYaml("scoreboard.yml");
        assertTrue(scoreboard.getBoolean("scoreboard.hide-numbers"));
        assertFalse(scoreboard.getStringList("scoreboard.title.frames").isEmpty());

        YamlConfiguration menus = loadYaml("menus.yml");
        assertNotNull(menus.getConfigurationSection("server-selector.items"));
        assertNotNull(menus.getConfigurationSection("lobby-selector.items"));

        YamlConfiguration hotbar = loadYaml("hotbar.yml");
        assertNotNull(hotbar.getConfigurationSection("items"));

        YamlConfiguration pluginYml = loadYaml("plugin.yml");
        assertTrue(pluginYml.getStringList("libraries").stream().anyMatch(lib -> lib.contains("mysql-connector-j")));
    }

    @Test
    void allLanguageFilesContainRequiredKeys() {
        List<String> files = List.of(
                "messages.yml",
                "lang/messages_es.yml",
                "lang/messages_en.yml",
                "lang/messages_fr.yml",
                "lang/messages_pt.yml"
        );
        List<String> requiredKeys = List.of(
                "prefix",
                "module-disabled",
                "queue-invalid-server",
                "parkour-action-blocked",
                "parkour-cancelled-teleport",
                "pet-renamed"
        );

        for (String path : files) {
            YamlConfiguration yaml = loadYaml(path);
            for (String key : requiredKeys) {
                assertTrue(yaml.isString(key) && !yaml.getString(key, "").isBlank(),
                        "Missing or empty key '" + key + "' in " + path);
            }
        }
    }

    private YamlConfiguration loadYaml(String resourcePath) {
        InputStream stream = getClass().getClassLoader().getResourceAsStream(resourcePath);
        assertNotNull(stream, "Missing resource: " + resourcePath);
        return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }
}
