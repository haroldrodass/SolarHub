package dev.eychro.solarHub.command.admin;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class BuildModeCommand implements CommandExecutor, TabCompleter {

    private final HubManager hubManager;

    public BuildModeCommand(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        ConfigManager config = hubManager.getConfigManager();
        MessagesManager messages = hubManager.getMessagesManager();
        Player senderPlayer = sender instanceof Player p ? p : null;

        Player target;
        boolean self;

        if (args.length > 0) {
            target = Bukkit.getPlayerExact(args[0]);
            self = senderPlayer != null && target != null && senderPlayer.getUniqueId().equals(target.getUniqueId());
            if (!self) {
                if (!config.hasPermission(sender, "command-build-others", Permissions.COMMAND_BUILD_OTHERS)) {
                    sender.sendMessage(messages.get(senderPlayer, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                    return true;
                }
                if (target == null) {
                    sender.sendMessage(messages.get(senderPlayer, "player-not-found", "%prefix%&cEl jugador especificado no está conectado."));
                    return true;
                }
            } else if (!config.hasPermission(sender, "command-build", Permissions.COMMAND_BUILD)) {
                sender.sendMessage(messages.get(senderPlayer, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
        } else {
            if (!config.hasPermission(sender, "command-build", Permissions.COMMAND_BUILD)) {
                sender.sendMessage(messages.get(senderPlayer, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            if (senderPlayer == null) {
                sender.sendMessage(messages.get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
                return true;
            }
            target = senderPlayer;
            self = true;
        }

        HubPlayer hubPlayer = hubManager.getPlayerDataService().getOrCreate(target);
        boolean nextState = !hubPlayer.isBuildMode();
        hubPlayer.setBuildMode(nextState);
        if (nextState && hubManager.getParkourManager().isInParkour(target)) {
            hubManager.getParkourManager().reset(target);
        }

        if (nextState) {
            target.sendMessage(messages.get(target, "build-enabled", "%prefix%&aModo construcción activado."));
        } else {
            target.sendMessage(messages.get(target, "build-disabled", "%prefix%&cModo construcción desactivado."));
        }

        if (!self) {
            String key = nextState ? "build-enabled-other" : "build-disabled-other";
            String def = nextState
                    ? "%prefix%&aModo construcción activado para &f%target%&a."
                    : "%prefix%&cModo construcción desactivado para &f%target%&c.";
            String raw = messages.getRaw(senderPlayer, key, def)
                    .replace("%prefix%", messages.getPrefix(senderPlayer))
                    .replace("%target%", target.getName());
            sender.sendMessage(TextUtil.format(senderPlayer, raw));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length == 1 && hubManager.getConfigManager().hasPermission(sender, "command-build-others", Permissions.COMMAND_BUILD_OTHERS)) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        return Collections.emptyList();
    }
}
