package dev.eychro.solarHub.command;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public abstract class BaseCommand implements CommandExecutor, TabCompleter {

    protected final HubManager hubManager;

    protected BaseCommand(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    protected abstract String getPermissionKey();

    protected abstract String getDefaultPermission();

    protected boolean isPlayerOnly() {
        return false;
    }

    protected abstract void execute(CommandSender sender, String label, String[] args);

    protected List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        ConfigManager config = hubManager.getConfigManager();
        MessagesManager messages = hubManager.getMessagesManager();

        Player player = sender instanceof Player p ? p : null;
        String permKey = getPermissionKey();
        if (permKey != null && !config.hasPermission(sender, permKey, getDefaultPermission())) {
            sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
            return true;
        }

        if (isPlayerOnly() && !(sender instanceof Player)) {
            sender.sendMessage(messages.get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
            return true;
        }

        execute(sender, label, args);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        return tabComplete(sender, args);
    }
}
