package dev.eychro.solarHub.module.announcement;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.util.TaskUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;

public class AnnouncementManager implements Module {

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final MessagesManager messagesManager;

    private BukkitTask task;
    private int index = 0;

    public AnnouncementManager(SolarHub plugin, ConfigManager configManager, MessagesManager messagesManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.messagesManager = messagesManager;
    }

    @Override
    public String getName() {
        return "Announcements";
    }

    @Override
    public void enable() {
        if (!configManager.isModuleEnabled("announcements")) {
            return;
        }
        if (task != null) {
            task.cancel();
            task = null;
        }
        List<String> messages = List.copyOf(configManager.getConfig().getStringList("announcements.messages"));
        if (messages.isEmpty()) {
            return;
        }
        long intervalTicks = Math.max(20L, configManager.getConfig().getLong("announcements.interval-seconds", 120L) * 20L);
        index = 0;

        task = TaskUtil.runTimer(plugin, () -> {
            String template = messages.get(index % messages.size());
            index = (index + 1) % messages.size();
            for (Player player : Bukkit.getOnlinePlayers()) {
                String raw = template.replace("%prefix%", messagesManager.getPrefix(player));
                player.sendMessage(TextUtil.format(player, raw));
            }
        }, intervalTicks, intervalTicks);
    }

    @Override
    public void disable() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
