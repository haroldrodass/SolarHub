package dev.eychro.solarHub.module.moderation;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ModerationManager implements Module {

    private final ConfigManager configManager;
    private final MessagesManager messagesManager;

    private volatile boolean chatMuted;
    private volatile boolean maintenanceMode;
    private volatile boolean commandBlockerEnabled;
    private volatile Set<String> blockedCommands = Set.of();

    public ModerationManager(ConfigManager configManager, MessagesManager messagesManager) {
        this.configManager = configManager;
        this.messagesManager = messagesManager;
    }

    @Override
    public String getName() {
        return "Moderation";
    }

    @Override
    public void enable() {
        this.maintenanceMode = configManager.getConfig().getBoolean("moderation.maintenance-mode", false);
        this.commandBlockerEnabled = configManager.getConfig().getBoolean("moderation.command-blocker.enabled", true);

        List<String> list = configManager.getConfig().getStringList("moderation.command-blocker.blocked-commands");
        if (list.isEmpty()) {
            list = List.of("pl", "plugins", "ver", "version", "about", "?", "icanhasbukkit", "bukkit:pl", "bukkit:plugins", "bukkit:ver", "bukkit:version", "bukkit:about", "bukkit:?");
        }
        Set<String> normalized = new HashSet<>(list.size());
        for (String cmd : list) {
            if (cmd != null && !cmd.isEmpty()) {
                String clean = cmd.startsWith("/") ? cmd.substring(1) : cmd;
                normalized.add(clean.toLowerCase(Locale.ROOT));
            }
        }
        this.blockedCommands = Set.copyOf(normalized);
    }

    @Override
    public void disable() {
        // Keep runtime state clean
    }

    public boolean isChatMuted() {
        return chatMuted;
    }

    public boolean toggleChatMute() {
        this.chatMuted = !this.chatMuted;
        return this.chatMuted;
    }

    public boolean isMaintenanceMode() {
        return maintenanceMode;
    }

    public void setMaintenanceMode(boolean enabled) {
        this.maintenanceMode = enabled;
        configManager.getConfig().set("moderation.maintenance-mode", enabled);
        configManager.save();
        if (enabled) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!configManager.hasPermission(player, "bypass-maintenance", Permissions.BYPASS_MAINTENANCE)) {
                    player.kick(messagesManager.get(player, "maintenance-kick",
                            "%prefix%&cEl servidor entró en modo mantenimiento. Vuelve más tarde."));
                }
            }
        }
    }

    public void clearChat(CommandSender sender) {
        String staffName = sender.getName();
        Component empty = Component.empty();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!configManager.hasPermission(player, "bypass-chat", Permissions.BYPASS_CHAT)) {
                for (int i = 0; i < 100; i++) {
                    player.sendMessage(empty);
                }
            }
            String raw = messagesManager.getRaw(player, "chat-cleared", "%prefix%&7El chat ha sido limpiado por &#FCB75C%player%&7.")
                    .replace("%prefix%", messagesManager.getPrefix(player))
                    .replace("%player%", staffName);
            player.sendMessage(TextUtil.format(player, raw));
        }
    }

    public boolean isCommandBlocked(String rawLabel) {
        return commandBlockerEnabled && isBlockedLabel(rawLabel, blockedCommands);
    }

    public static boolean isBlockedLabel(String rawLabel, Set<String> blocked) {
        if (rawLabel == null || rawLabel.isBlank() || blocked == null || blocked.isEmpty()) {
            return false;
        }
        String clean = rawLabel.trim();
        while (clean.startsWith("/")) {
            clean = clean.substring(1).trim();
        }
        if (clean.isEmpty()) {
            return false;
        }
        String lower = clean.toLowerCase(Locale.ROOT);
        if (blocked.contains(lower)) {
            return true;
        }
        int colon = lower.lastIndexOf(':');
        if (colon >= 0 && colon + 1 < lower.length()) {
            String base = lower.substring(colon + 1);
            return blocked.contains(base);
        }
        return false;
    }

    public boolean isCommandBlockerEnabled() {
        return commandBlockerEnabled;
    }
}
