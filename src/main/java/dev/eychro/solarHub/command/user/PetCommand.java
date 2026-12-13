package dev.eychro.solarHub.command.user;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class PetCommand implements CommandExecutor, TabCompleter {

    private final HubManager hubManager;

    public PetCommand(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        MessagesManager messages = hubManager.getMessagesManager();
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
            return true;
        }
        if (!hubManager.getCosmeticsManager().isEnabled()) {
            player.sendMessage(messages.get(player, "module-disabled", "%prefix%&cEste módulo está desactivado actualmente."));
            return true;
        }
        if (args.length == 0) {
            hubManager.getMenuManager().openPets(player);
            return true;
        }

        ConfigManager config = hubManager.getConfigManager();
        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("ride")) {
            if (!config.hasPermission(player, "pet-ride", Permissions.PET_RIDE)) {
                player.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            if (hubManager.getParkourManager().isInParkour(player)) {
                player.sendMessage(messages.get(player, "parkour-action-blocked", "%prefix%&cNo puedes usar eso durante el parkour."));
                return true;
            }
            if (!hubManager.getCosmeticsManager().ridePet(player)) {
                player.sendMessage(messages.get(player, "pet-not-active", "%prefix%&cNo tienes ninguna mascota activa."));
                return true;
            }
            return true;
        }

        if (sub.equals("name") && args.length >= 2) {
            if (!config.hasPermission(player, "pet-rename", Permissions.PET_RENAME)) {
                player.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            String newName = TextUtil.sanitizeUserText(String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
            if (newName.isEmpty()) {
                player.sendMessage(messages.get(player, "pet-usage", "%prefix%&7Uso: &f/pet <name <nombre> | ride>"));
                return true;
            }
            if (newName.length() > 32) {
                newName = newName.substring(0, 32);
            }
            String activePetId = hubManager.getCosmeticsManager().getPetId(player);
            if (activePetId == null || !hubManager.getCosmeticsManager().renamePet(player, newName)) {
                player.sendMessage(messages.get(player, "pet-not-active", "%prefix%&cNo tienes ninguna mascota activa."));
                return true;
            }
            HubPlayer hubPlayer = hubManager.getPlayerDataService().getOrCreate(player);
            hubPlayer.setPetName(activePetId, newName);
            hubManager.getPlayerDataService().save(hubPlayer);
            String raw = messages.getRaw(player, "pet-renamed", "%prefix%&aMascota renombrada a %name%&a.")
                    .replace("%prefix%", messages.getPrefix(player));
            player.sendMessage(TextUtil.formatWithComponent(player, raw, "%name%", TextUtil.colorUserText(newName)));
            return true;
        }

        player.sendMessage(messages.get(player, "pet-usage", "%prefix%&7Uso: &f/pet <name <nombre> | ride>"));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("name", "ride").stream().filter(s -> s.startsWith(prefix)).toList();
        }
        return Collections.emptyList();
    }
}
