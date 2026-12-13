package dev.eychro.solarHub.module.scoreboard;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.ScoreboardConfig;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.TextUtil;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ScoreboardManager implements Module {

    private static final int MAX_LINES = 15;

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final ScoreboardConfig config;
    private final Map<UUID, Scoreboard> playerBoards = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastRenderedTitles = new ConcurrentHashMap<>();
    private final Map<UUID, String[]> lastRenderedLines = new ConcurrentHashMap<>();

    private BukkitTask titleTask;
    private BukkitTask linesTask;
    private int titleIndex = 0;
    private int linesTick = 0;

    public ScoreboardManager(SolarHub plugin, ConfigManager configManager, ScoreboardConfig config) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.config = config;
    }

    @Override
    public String getName() {
        return "Scoreboard";
    }

    @Override
    public void enable() {
        if (!isEnabled()) {
            return;
        }

        titleIndex = 0;
        linesTick = 0;

        for (Player player : Bukkit.getOnlinePlayers()) {
            createBoard(player);
        }

        List<String> titleFrames = config.getTitleFrames();
        boolean dynamicTitle = titleFrames.size() > 1
                || (!titleFrames.isEmpty() && titleFrames.getFirst().indexOf('%') >= 0);
        if (dynamicTitle) {
            titleTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                List<String> frames = config.getTitleFrames();
                if (frames.isEmpty()) {
                    return;
                }
                titleIndex = (titleIndex + 1) % frames.size();
                String rawTitle = frames.get(titleIndex);
                for (Player player : Bukkit.getOnlinePlayers()) {
                    Scoreboard board = playerBoards.get(player.getUniqueId());
                    if (board == null) {
                        continue;
                    }
                    Objective objective = board.getObjective("solarhub");
                    if (objective != null) {
                        String resolvedTitle = TextUtil.replacePlaceholders(player, rawTitle);
                        if (!resolvedTitle.equals(lastRenderedTitles.put(player.getUniqueId(), resolvedTitle))) {
                            objective.displayName(TextUtil.color(resolvedTitle));
                        }
                    }
                }
            }, config.getTitleInterval(), config.getTitleInterval());
        }

        linesTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            linesTick++;
            for (Player player : Bukkit.getOnlinePlayers()) {
                updateLines(player);
            }
        }, 0L, config.getLinesInterval());
    }

    @Override
    public void disable() {
        if (titleTask != null) {
            titleTask.cancel();
            titleTask = null;
        }
        if (linesTask != null) {
            linesTask.cancel();
            linesTask = null;
        }
        org.bukkit.scoreboard.ScoreboardManager manager = Bukkit.getScoreboardManager();
        for (UUID uuid : playerBoards.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                player.setScoreboard(manager.getMainScoreboard());
            }
        }
        playerBoards.clear();
        lastRenderedTitles.clear();
        lastRenderedLines.clear();
    }

    public void createBoard(Player player) {
        if (!isEnabled()
                || !configManager.hasPermission(player, "scoreboard-view", Permissions.SCOREBOARD_VIEW)
                || config.getScoreboardDisabledWorlds().contains(player.getWorld().getName())) {
            return;
        }

        org.bukkit.scoreboard.ScoreboardManager manager = Bukkit.getScoreboardManager();
        Scoreboard board = manager.getNewScoreboard();

        List<String> titleFrames = config.getTitleFrames();
        String initialTitle = titleFrames.isEmpty()
                ? TextUtil.BRAND
                : titleFrames.get(titleIndex % titleFrames.size());
        String resolvedInitialTitle = TextUtil.replacePlaceholders(player, initialTitle);

        Objective objective = board.registerNewObjective(
                "solarhub",
                Criteria.DUMMY,
                TextUtil.color(resolvedInitialTitle)
        );
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        if (config.isScoreboardHideNumbers()) {
            objective.numberFormat(NumberFormat.blank());
        }

        List<List<String>> lineFrames = config.getLineFrames();
        int lineCount = Math.min(lineFrames.size(), MAX_LINES);

        for (int i = 0; i < lineCount; i++) {
            String entry = "\u00A7" + Integer.toHexString(i) + "\u00A7r";
            Team team = board.registerNewTeam("line_" + i);
            team.addEntry(entry);
            objective.getScore(entry).setScore(lineCount - i);
        }

        playerBoards.put(player.getUniqueId(), board);
        lastRenderedTitles.put(player.getUniqueId(), resolvedInitialTitle);
        lastRenderedLines.put(player.getUniqueId(), new String[lineCount]);
        player.setScoreboard(board);
        updateLines(player);
    }

    public void removeBoard(Player player) {
        lastRenderedTitles.remove(player.getUniqueId());
        lastRenderedLines.remove(player.getUniqueId());
        if (playerBoards.remove(player.getUniqueId()) != null && player.isOnline()) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    public void handleWorldChange(Player player) {
        if (!isEnabled()
                || !configManager.hasPermission(player, "scoreboard-view", Permissions.SCOREBOARD_VIEW)
                || config.getScoreboardDisabledWorlds().contains(player.getWorld().getName())) {
            removeBoard(player);
        } else if (!playerBoards.containsKey(player.getUniqueId())) {
            createBoard(player);
        }
    }

    private boolean isEnabled() {
        return configManager.isModuleEnabled("scoreboard") && config.isScoreboardEnabled();
    }

    private void updateLines(Player player) {
        Scoreboard board = playerBoards.get(player.getUniqueId());
        if (board == null) {
            return;
        }

        List<List<String>> lineFrames = config.getLineFrames();
        int lineCount = Math.min(lineFrames.size(), MAX_LINES);
        String[] cache = lastRenderedLines.computeIfAbsent(player.getUniqueId(), k -> new String[lineCount]);

        for (int i = 0; i < lineCount; i++) {
            Team team = board.getTeam("line_" + i);
            if (team == null) {
                continue;
            }
            List<String> frames = lineFrames.get(i);
            if (frames.isEmpty()) {
                continue;
            }
            String rawLine = frames.get(linesTick % frames.size());
            String resolved = TextUtil.replacePlaceholders(player, rawLine);
            if (i < cache.length && resolved.equals(cache[i])) {
                continue;
            }
            if (i < cache.length) {
                cache[i] = resolved;
            }
            Component formatted = TextUtil.color(resolved);
            team.prefix(formatted);
        }
    }
}
