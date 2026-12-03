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

public class TablistManager implements Module {

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final ScoreboardConfig config;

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
                        player.sendPlayerListHeader(buildComponent(player, headers, headerIndex));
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
                        player.sendPlayerListFooter(buildComponent(player, footers, footerIndex));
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
    }

    public void applyPlayer(Player player) {
        if (!isEnabled() || !isEligible(player)) {
            return;
        }
        sendHeaderAndFooter(player);
        updatePlayerName(player);
    }

    public void handleWorldChange(Player player) {
        if (!isEnabled() || !isEligible(player)) {
            clearPlayer(player);
        } else {
            applyPlayer(player);
        }
    }

    private void clearPlayer(Player player) {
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
        Component header = buildComponent(player, config.getTabHeaderFrames(), headerIndex);
        Component footer = buildComponent(player, config.getTabFooterFrames(), footerIndex);
        player.sendPlayerListHeaderAndFooter(header, footer);
    }

    private void updatePlayerName(Player player) {
        if (!config.isTabPlayerFormatEnabled()) {
            return;
        }
        player.playerListName(TextUtil.format(player, config.getTabPlayerFormat()));
    }

    private Component buildComponent(Player player, List<List<String>> frames, int index) {
        if (frames.isEmpty()) {
            return Component.empty();
        }
        List<String> lines = frames.get(index % frames.size());
        if (lines.isEmpty()) {
            return Component.empty();
        }
        String joined = String.join("\n", lines);
        return TextUtil.format(player, joined);
    }
}
