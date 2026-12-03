package dev.eychro.solarHub.command.admin;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.Permissions;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class SetSpawnCommand implements CommandExecutor {

    private final HubManager hubManager;

    public SetSpawnCommand(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        ConfigManager config = hubManager.getConfigManager();
        MessagesManager messages = hubManager.getMessagesManager();

        Player senderPlayer = sender instanceof Player p ? p : null;

        if (!config.hasPermission(sender, "command-setspawn", Permissions.COMMAND_SETSPAWN)) {
            sender.sendMessage(messages.get(senderPlayer, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
            return true;
        }

        hubManager.getSpawnManager().setSpawnLocation(player.getLocation());
        player.sendMessage(messages.get(player, "spawn-set", "%prefix%&aEl spawn de %brand% &aha sido establecido en tu ubicación."));
        return true;
    }
}
