package dev.eychro.solarHub.config;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ScoreboardConfig {

    private record Snapshot(
            FileConfiguration config,
            boolean scoreboardEnabled,
            boolean scoreboardHideNumbers,
            List<String> scoreboardDisabledWorlds,
            long titleInterval,
            List<String> titleFrames,
            long linesInterval,
            List<List<String>> lineFrames,
            boolean tablistEnabled,
            List<String> tablistDisabledWorlds,
            long tabHeaderInterval,
            List<List<String>> tabHeaderFrames,
            long tabFooterInterval,
            List<List<String>> tabFooterFrames,
            boolean tabPlayerFormatEnabled,
            String tabPlayerFormat
    ) {
    }

    private final SolarHub plugin;
    private volatile Snapshot snapshot;

    public ScoreboardConfig(SolarHub plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "scoreboard.yml");
        if (!file.exists()) {
            plugin.saveResource("scoreboard.yml", false);
        }
        FileConfiguration loaded = YamlConfiguration.loadConfiguration(file);

        List<String> titles = loaded.getStringList("scoreboard.title.frames");
        this.snapshot = new Snapshot(
                loaded,
                loaded.getBoolean("scoreboard.enabled", true),
                loaded.getBoolean("scoreboard.hide-numbers", true),
                List.copyOf(loaded.getStringList("scoreboard.disabled-worlds")),
                Math.max(1L, loaded.getLong("scoreboard.title.interval", 4L)),
                titles.isEmpty() ? List.of(TextUtil.BRAND) : List.copyOf(titles),
                Math.max(1L, loaded.getLong("scoreboard.lines.interval", 20L)),
                parseLineFrames(loaded),
                loaded.getBoolean("tablist.enabled", true),
                List.copyOf(loaded.getStringList("tablist.disabled-worlds")),
                Math.max(1L, loaded.getLong("tablist.header.interval", 10L)),
                parseMultiLineFrames(loaded, "tablist.header.frames"),
                Math.max(1L, loaded.getLong("tablist.footer.interval", 10L)),
                parseMultiLineFrames(loaded, "tablist.footer.frames"),
                loaded.getBoolean("tablist.player-format.enabled", true),
                loaded.getString("tablist.player-format.format", "&7%player%")
        );
    }

    public void reload() {
        load();
    }

    public boolean isScoreboardEnabled() {
        return snapshot.scoreboardEnabled();
    }

    public boolean isScoreboardHideNumbers() {
        return snapshot.scoreboardHideNumbers();
    }

    public List<String> getScoreboardDisabledWorlds() {
        return snapshot.scoreboardDisabledWorlds();
    }

    public long getTitleInterval() {
        return snapshot.titleInterval();
    }

    public List<String> getTitleFrames() {
        return snapshot.titleFrames();
    }

    public long getLinesInterval() {
        return snapshot.linesInterval();
    }

    public List<List<String>> getLineFrames() {
        return snapshot.lineFrames();
    }

    public boolean isTablistEnabled() {
        return snapshot.tablistEnabled();
    }

    public List<String> getTablistDisabledWorlds() {
        return snapshot.tablistDisabledWorlds();
    }

    public long getTabHeaderInterval() {
        return snapshot.tabHeaderInterval();
    }

    public List<List<String>> getTabHeaderFrames() {
        return snapshot.tabHeaderFrames();
    }

    public long getTabFooterInterval() {
        return snapshot.tabFooterInterval();
    }

    public List<List<String>> getTabFooterFrames() {
        return snapshot.tabFooterFrames();
    }

    public boolean isTabPlayerFormatEnabled() {
        return snapshot.tabPlayerFormatEnabled();
    }

    public String getTabPlayerFormat() {
        return snapshot.tabPlayerFormat();
    }

    private List<List<String>> parseLineFrames(FileConfiguration config) {
        List<?> rawList = config.getList("scoreboard.lines.content");
        if (rawList == null || rawList.isEmpty()) {
            return List.of();
        }

        List<List<String>> parsed = new ArrayList<>(rawList.size());
        for (Object entry : rawList) {
            if (entry instanceof List<?> list) {
                List<String> frames = new ArrayList<>(list.size());
                for (Object item : list) {
                    frames.add(item == null ? "" : String.valueOf(item));
                }
                if (!frames.isEmpty()) {
                    parsed.add(List.copyOf(frames));
                }
            } else {
                parsed.add(List.of(entry == null ? "" : String.valueOf(entry)));
            }
        }
        return List.copyOf(parsed);
    }

    private List<List<String>> parseMultiLineFrames(FileConfiguration config, String path) {
        List<?> rawFrames = config.getList(path);
        if (rawFrames == null || rawFrames.isEmpty()) {
            return List.of();
        }

        List<List<String>> frames = new ArrayList<>(rawFrames.size());
        for (Object frame : rawFrames) {
            if (frame instanceof List<?> lines) {
                List<String> parsedLines = new ArrayList<>(lines.size());
                for (Object line : lines) {
                    parsedLines.add(line == null ? "" : String.valueOf(line));
                }
                frames.add(List.copyOf(parsedLines));
            } else if (frame != null) {
                frames.add(List.of(String.valueOf(frame)));
            }
        }
        return List.copyOf(frames);
    }

    public FileConfiguration getConfig() {
        return snapshot.config();
    }
}
