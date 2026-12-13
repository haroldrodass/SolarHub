package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.module.moderation.ModerationManager;
import dev.eychro.solarHub.util.Permissions;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerLoginEvent;

public class CommandProtectionListener implements Listener {

    private final HubManager hubManager;

    public CommandProtectionListener(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onLogin(PlayerLoginEvent event) {
        ModerationManager moderation = hubManager.getModerationManager();
        if (!moderation.isMaintenanceMode()) {
            return;
        }
        Player player = event.getPlayer();
        ConfigManager config = hubManager.getConfigManager();
        if (!config.hasPermission(player, "bypass-maintenance", Permissions.BYPASS_MAINTENANCE)) {
            MessagesManager messages = hubManager.getMessagesManager();
            event.disallow(
                    PlayerLoginEvent.Result.KICK_WHITELIST,
                    messages.get(player, "maintenance-kick",
                            "%prefix%&cEl servidor está en modo mantenimiento. Vuelve más tarde.")
            );
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        ModerationManager moderation = hubManager.getModerationManager();
        if (!moderation.isCommandBlockerEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (hubManager.getConfigManager().hasPermission(player, "bypass-commands", Permissions.BYPASS_COMMANDS)) {
            return;
        }
        String message = event.getMessage().trim();
        while (message.startsWith("/")) {
            message = message.substring(1).trim();
        }
        if (message.isEmpty()) {
            return;
        }
        String label = message.split("\\s+")[0];
        if (moderation.isCommandBlocked(label)) {
            event.setCancelled(true);
            player.sendMessage(hubManager.getMessagesManager().get(
                    player, "command-blocked", "%prefix%&cNo tienes permisos para usar ese comando."));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCommandSend(PlayerCommandSendEvent event) {
        ModerationManager moderation = hubManager.getModerationManager();
        if (!moderation.isCommandBlockerEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (hubManager.getConfigManager().hasPermission(player, "bypass-commands", Permissions.BYPASS_COMMANDS)) {
            return;
        }
        event.getCommands().removeIf(moderation::isCommandBlocked);
    }
}
