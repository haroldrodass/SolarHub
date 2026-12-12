package dev.eychro.solarHub.module.tablist;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.ScoreboardConfig;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TablistManager implements Module {

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final ScoreboardConfig config;
    private final Map<UUID, String> lastHeaders = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastFooters = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastNames = new ConcurrentHashMap<>();

    private BukkitTask headerTask;
    private BukkitTask footerTask;
    private int headerIndex = 0;
    private int footerIndex = 0;

    public TablistManager(SolarHub plugin, ConfigManager configManager, ScoreboardConfig config) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.config = config;
    }

    @Override
    public String getName() {
        return "Tablist";
    }

    @Override
    public void enable() {
        if (!isEnabled()) {
            return;
        }

        headerIndex = 0;
        footerIndex = 0;
        lastHeaders.clear();
        lastFooters.clear();
        lastNames.clear();

        for (Player player : Bukkit.getOnlinePlayers()) {
            applyPlayer(player);
        }

        long headerInterval = config.getTabHeaderInterval();
        long footerInterval = config.getTabFooterInterval();

        if (headerInterval == footerInterval) {
            headerTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                List<List<String>> headers = config.getTabHeaderFrames();
                List<List<String>> footers = config.getTabFooterFrames();
                if (!headers.isEmpty()) {
                    headerIndex = (headerIndex + 1) % headers.size();
                }
                if (!footers.isEmpty()) {
                    footerIndex = (footerIndex + 1) % footers.size();
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    sendHeaderAndFooter(player);
                    updatePlayerName(player);
                }
            }, headerInterval, headerInterval);
        } else {
            headerTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                List<List<String>> headers = config.getTabHeaderFrames();
                if (!headers.isEmpty()) {
                    headerIndex = (headerIndex + 1) % headers.size();
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (isEligible(player)) {
                        String resolved = resolveFrame(player, headers, headerIndex);
                        if (!resolved.equals(lastHeaders.put(player.getUniqueId(), resolved))) {
                            player.sendPlayerListHeader(TextUtil.color(resolved));
                        }
                        updatePlayerName(player);
                    }
                }
            }, headerInterval, headerInterval);

            footerTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                List<List<String>> footers = config.getTabFooterFrames();
                if (!footers.isEmpty()) {
                    footerIndex = (footerIndex + 1) % footers.size();
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (isEligible(player)) {
                        String resolved = resolveFrame(player, footers, footerIndex);
                        if (!resolved.equals(lastFooters.put(player.getUniqueId(), resolved))) {
                            player.sendPlayerListFooter(TextUtil.color(resolved));
                        }
                    }
                }
            }, footerInterval, footerInterval);
        }
    }

    @Override
    public void disable() {
        if (headerTask != null) {
            headerTask.cancel();
            headerTask = null;
        }
        if (footerTask != null) {
            footerTask.cancel();
            footerTask = null;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            clearPlayer(player);
        }
        lastHeaders.clear();
        lastFooters.clear();
        lastNames.clear();
    }

    public void applyPlayer(Player player) {
        if (!isEnabled() || !isEligible(player)) {
            return;
        }
        sendHeaderAndFooter(player);
        updatePlayerName(player);
    }

    public void removePlayer(Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        lastHeaders.remove(uuid);
        lastFooters.remove(uuid);
        lastNames.remove(uuid);
    }

    public void handleWorldChange(Player player) {
        if (!isEnabled() || !isEligible(player)) {
            clearPlayer(player);
        } else {
            removePlayer(player);
            applyPlayer(player);
        }
    }

    private void clearPlayer(Player player) {
        removePlayer(player);
        player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
        player.playerListName(null);
    }

    private boolean isEligible(Player player) {
        return configManager.hasPermission(player, "tablist-view", Permissions.TABLIST_VIEW)
                && !config.getTablistDisabledWorlds().contains(player.getWorld().getName());
    }

    private boolean isEnabled() {
        return configManager.isModuleEnabled("tablist") && config.isTablistEnabled();
    }

    private void sendHeaderAndFooter(Player player) {
        if (!isEligible(player)) {
            return;
        }
        UUID uuid = player.getUniqueId();
        String resolvedHeader = resolveFrame(player, config.getTabHeaderFrames(), headerIndex);
        String resolvedFooter = resolveFrame(player, config.getTabFooterFrames(), footerIndex);
        boolean headerChanged = !resolvedHeader.equals(lastHeaders.put(uuid, resolvedHeader));
        boolean footerChanged = !resolvedFooter.equals(lastFooters.put(uuid, resolvedFooter));
        if (headerChanged || footerChanged) {
            player.sendPlayerListHeaderAndFooter(TextUtil.color(resolvedHeader), TextUtil.color(resolvedFooter));
        }
    }

    private void updatePlayerName(Player player) {
        if (!config.isTabPlayerFormatEnabled()) {
            return;
        }
        String resolved = TextUtil.replacePlaceholders(player, config.getTabPlayerFormat());
        if (!resolved.equals(lastNames.put(player.getUniqueId(), resolved))) {
            player.playerListName(TextUtil.color(resolved));
        }
    }

    private String resolveFrame(Player player, List<List<String>> frames, int index) {
        if (frames.isEmpty()) {
            return "";
        }
        List<String> lines = frames.get(index % frames.size());
        if (lines.isEmpty()) {
            return "";
        }
        return TextUtil.replacePlaceholders(player, String.join("\n", lines));
    }
}
