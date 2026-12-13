package dev.eychro.solarHub.command.admin;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public class SolarHubCommand implements CommandExecutor, TabCompleter {

    private final HubManager hubManager;

    public SolarHubCommand(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        ConfigManager config = hubManager.getConfigManager();
        MessagesManager messages = hubManager.getMessagesManager();
        Player player = sender instanceof Player p ? p : null;

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!config.hasPermission(sender, "command-reload", Permissions.COMMAND_RELOAD)) {
                sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            try {
                hubManager.reload();
                sender.sendMessage(messages.get(player, "reload", "%prefix%&aConfiguración de %brand% &arecargada correctamente."));
            } catch (Exception e) {
                hubManager.getPlugin().getLogger().log(Level.SEVERE, "Error al recargar SolarHub", e);
                sender.sendMessage(messages.get(player, "reload-error", "%prefix%&cOcurrió un error al recargar la configuración. Revisa la consola."));
            }
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("npc")) {
            if (!config.hasPermission(sender, "command-use", Permissions.COMMAND_USE)) {
                sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            handleNpc(sender, player, args, messages);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("hologram")) {
            if (!config.hasPermission(sender, "command-use", Permissions.COMMAND_USE)) {
                sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            handleHologram(sender, player, args, messages);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("parkour")) {
            if (args.length >= 2 && args[1].equalsIgnoreCase("top")) {
                sendParkourTop(sender, player, messages);
                return true;
            }
            if (!config.hasPermission(sender, "command-use", Permissions.COMMAND_USE)) {
                sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            handleParkour(sender, player, args, messages);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("mutechat")) {
            if (!config.hasPermission(sender, "command-moderation", Permissions.COMMAND_MODERATION)) {
                sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            boolean muted = hubManager.getModerationManager().toggleChatMute();
            String key = muted ? "chat-mute-enabled" : "chat-mute-disabled";
            String def = muted ? "%prefix%&cEl chat del Hub ha sido silenciado." : "%prefix%&aEl chat del Hub ha sido reactivado.";
            for (Player online : org.bukkit.Bukkit.getOnlinePlayers()) {
                online.sendMessage(messages.get(online, key, def));
            }
            if (player == null) {
                sender.sendMessage(messages.get(key, def));
            }
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("clearchat")) {
            if (!config.hasPermission(sender, "command-moderation", Permissions.COMMAND_MODERATION)) {
                sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            hubManager.getModerationManager().clearChat(sender);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("maintenance")) {
            if (!config.hasPermission(sender, "command-moderation", Permissions.COMMAND_MODERATION)) {
                sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return true;
            }
            boolean next = args.length >= 2
                    ? args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("true")
                    : !hubManager.getModerationManager().isMaintenanceMode();
            hubManager.getModerationManager().setMaintenanceMode(next);
            String key = next ? "maintenance-enabled" : "maintenance-disabled";
            String def = next ? "%prefix%&cModo mantenimiento activado." : "%prefix%&aModo mantenimiento desactivado.";
            sender.sendMessage(messages.get(player, key, def));
            return true;
        }

        if (!config.hasPermission(sender, "command-use", Permissions.COMMAND_USE)
                && !config.hasPermission(sender, "command-reload", Permissions.COMMAND_RELOAD)) {
            sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
            return true;
        }

        sender.sendMessage(messages.get(player, "usage", "%prefix%&7Usa &f/solarhub reload &7para recargar la configuración."));
        return true;
    }

    private void handleNpc(CommandSender sender, Player player, String[] args, MessagesManager messages) {
        if (!hubManager.getNpcManager().isAvailable()) {
            sender.sendMessage(messages.get(player, "npc-requires-plugin",
                    "%prefix%&ePara usar los NPCs necesitas instalar &fFancyNpcs &7(dependencia recomendada)."));
            return;
        }
        if (args.length >= 4 && args[1].equalsIgnoreCase("spawn")) {
            if (player == null) {
                sender.sendMessage(messages.get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
                return;
            }
            String id = args[2];
            String action = args[3];
            String name = args.length > 4 ? String.join(" ", Arrays.copyOfRange(args, 4, args.length)) : id;
            boolean created = hubManager.getNpcManager().spawnNpc(id, player.getUniqueId(), EntityType.PLAYER, player.getLocation(), name, action);
            if (!created) {
                player.sendMessage(messages.get(player, "module-disabled", "%prefix%&cEste módulo está desactivado actualmente."));
                return;
            }
            String raw = messages.getRaw(player, "npc-spawned", "%prefix%&aNPC &#FCB75C%id% &acreado correctamente.")
                    .replace("%prefix%", messages.getPrefix(player));
            player.sendMessage(TextUtil.formatWithLiteral(player, raw, "%id%", id));
            return;
        }

        if (args.length >= 3 && args[1].equalsIgnoreCase("remove")) {
            String id = args[2];
            boolean removed = hubManager.getNpcManager().removeNpc(id);
            String key = removed ? "npc-removed" : "npc-not-found";
            String def = removed ? "%prefix%&cNPC &#FCB75C%id% &celiminado." : "%prefix%&cNo se encontró ningún NPC con ID &#FCB75C%id%&c.";
            String raw = messages.getRaw(player, key, def)
                    .replace("%prefix%", messages.getPrefix(player))
                    .replace("%id%", id);
            sender.sendMessage(TextUtil.format(player, raw));
            return;
        }

        sender.sendMessage(messages.get(player, "npc-usage", "%prefix%&7Uso: &f/solarhub npc <spawn <id> <acción> [nombre] | remove <id>>"));
    }

    private void handleHologram(CommandSender sender, Player player, String[] args, MessagesManager messages) {
        if (!hubManager.getHologramManager().isAvailable()) {
            sender.sendMessage(messages.get(player, "hologram-requires-plugin",
                    "%prefix%&ePara usar los hologramas necesitas instalar &fDecentHolograms &7(dependencia recomendada)."));
            return;
        }
        if (args.length >= 4 && args[1].equalsIgnoreCase("create")) {
            if (player == null) {
                sender.sendMessage(messages.get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
                return;
            }
            String id = args[2];
            String text = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
            List<String> lines = Arrays.asList(text.split("\\|"));
            boolean created = hubManager.getHologramManager().createHologram(id, player.getLocation(), lines);
            if (!created) {
                player.sendMessage(messages.get(player, "module-disabled", "%prefix%&cEste módulo está desactivado actualmente."));
                return;
            }
            String raw = messages.getRaw(player, "hologram-created", "%prefix%&aHolograma &#FCB75C%id% &acreado correctamente.")
                    .replace("%prefix%", messages.getPrefix(player));
            player.sendMessage(TextUtil.formatWithLiteral(player, raw, "%id%", id));
            return;
        }

        if (args.length >= 3 && args[1].equalsIgnoreCase("remove")) {
            String id = args[2];
            boolean removed = hubManager.getHologramManager().removeHologram(id);
            String key = removed ? "hologram-removed" : "hologram-not-found";
            String def = removed ? "%prefix%&cHolograma &#FCB75C%id% &celiminado." : "%prefix%&cNo se encontró ningún holograma con ID &#FCB75C%id%&c.";
            String raw = messages.getRaw(player, key, def)
                    .replace("%prefix%", messages.getPrefix(player))
                    .replace("%id%", id);
            sender.sendMessage(TextUtil.format(player, raw));
            return;
        }

        sender.sendMessage(messages.get(player, "hologram-usage", "%prefix%&7Uso: &f/solarhub hologram <create <id> <linea1|linea2> | remove <id>>"));
    }

    private void handleParkour(CommandSender sender, Player player, String[] args, MessagesManager messages) {
        if (player == null) {
            sender.sendMessage(messages.get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
            return;
        }
        if (args.length >= 2) {
            switch (args[1].toLowerCase(Locale.ROOT)) {
                case "setstart" -> {
                    hubManager.getParkourManager().setStartLocation(player.getLocation());
                    player.sendMessage(messages.get(player, "parkour-start-set", "%prefix%&aInicio de parkour establecido."));
                    return;
                }
                case "setcheckpoint" -> {
                    hubManager.getParkourManager().addCheckpointLocation(player.getLocation());
                    player.sendMessage(messages.get(player, "parkour-checkpoint-added", "%prefix%&aCheckpoint de parkour añadido."));
                    return;
                }
                case "setend" -> {
                    hubManager.getParkourManager().setEndLocation(player.getLocation());
                    player.sendMessage(messages.get(player, "parkour-end-set", "%prefix%&aMeta de parkour establecida."));
                    return;
                }
                case "reset" -> {
                    hubManager.getParkourManager().reset(player);
                    dev.eychro.solarHub.model.HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
                    if (player.getGameMode() != org.bukkit.GameMode.CREATIVE && player.getGameMode() != org.bukkit.GameMode.SPECTATOR) {
                        boolean allowFlight = (hubPlayer != null && hubPlayer.isFlying()
                                && hubManager.getConfigManager().hasPermission(player, "command-fly", Permissions.COMMAND_FLY))
                                || ((hubPlayer == null || hubPlayer.isDoubleJumpEnabled())
                                && hubManager.getConfigManager().isModuleEnabled("double-jump")
                                && hubManager.getConfigManager().hasPermission(player, "doublejump-use", Permissions.DOUBLE_JUMP_USE));
                        player.setAllowFlight(allowFlight);
                    }
                    player.sendMessage(messages.get(player, "parkour-reset", "%prefix%&cParkour reiniciado."));
                    return;
                }
            }
        }
        sender.sendMessage(messages.get(player, "parkour-usage", "%prefix%&7Uso: &f/solarhub parkour <setstart|setcheckpoint|setend|reset|top>"));
    }

    private void sendParkourTop(CommandSender sender, Player player, MessagesManager messages) {
        List<dev.eychro.solarHub.module.parkour.ParkourManager.ParkourRecord> top = hubManager.getParkourManager().getTopRecords(10);
        sender.sendMessage(messages.get(player, "parkour-top-header", "%prefix%&#FCB75C&lTop 10 Parkour:"));
        if (top.isEmpty()) {
            sender.sendMessage(messages.get(player, "parkour-top-empty", "&7Aún no hay récords registrados."));
            return;
        }
        int rank = 1;
        for (dev.eychro.solarHub.module.parkour.ParkourManager.ParkourRecord rec : top) {
            String raw = messages.getRaw(player, "parkour-top-entry", "&#FCB75C#%rank% &f%player% &8- &a%time%s")
                    .replace("%rank%", String.valueOf(rank))
                    .replace("%player%", rec.playerName())
                    .replace("%time%", dev.eychro.solarHub.module.parkour.ParkourManager.formatTime(rec.timeMs()));
            sender.sendMessage(TextUtil.format(player, raw));
            rank++;
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        ConfigManager config = hubManager.getConfigManager();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> completions = new ArrayList<>();
            if (config.hasPermission(sender, "command-reload", Permissions.COMMAND_RELOAD)) {
                completions.add("reload");
            }
            if (config.hasPermission(sender, "command-use", Permissions.COMMAND_USE)) {
                completions.addAll(List.of("npc", "hologram", "parkour"));
            }
            if (config.hasPermission(sender, "command-moderation", Permissions.COMMAND_MODERATION)) {
                completions.addAll(List.of("mutechat", "clearchat", "maintenance"));
            }
            return completions.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length == 2) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> options = switch (args[0].toLowerCase(Locale.ROOT)) {
                case "npc" -> config.hasPermission(sender, "command-use", Permissions.COMMAND_USE) ? List.of("spawn", "remove") : Collections.emptyList();
                case "hologram" -> config.hasPermission(sender, "command-use", Permissions.COMMAND_USE) ? List.of("create", "remove") : Collections.emptyList();
                case "parkour" -> config.hasPermission(sender, "command-use", Permissions.COMMAND_USE)
                        ? List.of("setstart", "setcheckpoint", "setend", "reset", "top")
                        : List.of("top");
                case "maintenance" -> config.hasPermission(sender, "command-moderation", Permissions.COMMAND_MODERATION) ? List.of("on", "off") : Collections.emptyList();
                default -> Collections.emptyList();
            };
            return options.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        return Collections.emptyList();
    }
}
