package dev.eychro.solarHub.command.user;

import dev.eychro.solarHub.core.HubManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CosmeticsCommand implements CommandExecutor {

    private final HubManager hubManager;

    public CosmeticsCommand(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(hubManager.getMessagesManager().get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
            return true;
        }
        hubManager.getMenuManager().openCosmetics(player);
        return true;
    }
}
