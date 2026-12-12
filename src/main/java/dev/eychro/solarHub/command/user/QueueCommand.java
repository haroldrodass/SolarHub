package dev.eychro.solarHub.command.user;

import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.TextUtil;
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

public class QueueCommand implements CommandExecutor, TabCompleter {

    private final HubManager hubManager;
    private final boolean leaveOnly;

    public QueueCommand(HubManager hubManager, boolean leaveOnly) {
        this.hubManager = hubManager;
        this.leaveOnly = leaveOnly;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        MessagesManager messages = hubManager.getMessagesManager();
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only", "%prefix%&cEste comando solo puede ser usado por un jugador."));
            return true;
        }

        if (leaveOnly || args.length == 0) {
            if (hubManager.getQueueManager().leaveAll(player)) {
                player.sendMessage(messages.get(player, "queue-left", "%prefix%&cHas salido de la cola."));
            } else {
                player.sendMessage(messages.get(player, "queue-not-in", "%prefix%&7No estás en ninguna cola."));
            }
            return true;
        }

        String resolvedServer = hubManager.getQueueManager().resolveAllowedServer(args[0]);
        if (resolvedServer == null) {
            String raw = messages.getRaw(player, "queue-invalid-server", "%prefix%&cEl servidor &#FCB75C%server% &cno existe o no tiene cola habilitada.")
                    .replace("%prefix%", messages.getPrefix(player));
            player.sendMessage(TextUtil.formatWithLiteral(player, raw, "%server%", args[0]));
            return true;
        }

        if (hubManager.getQueueManager().joinQueue(player, resolvedServer)) {
            int pos = hubManager.getQueueManager().getPosition(player, resolvedServer);
            String raw = messages.getRaw(player, "queue-joined", "%prefix%&aEntraste a la cola de &#FCB75C%server% &7(Posición: &f#%pos%&7).")
                    .replace("%prefix%", messages.getPrefix(player))
                    .replace("%pos%", String.valueOf(pos));
            player.sendMessage(TextUtil.formatWithLiteral(player, raw, "%server%", resolvedServer));
        } else {
            String raw = messages.getRaw(player, "queue-already", "%prefix%&eYa estás en la cola de &#FCB75C%server%&e.")
                    .replace("%prefix%", messages.getPrefix(player));
            player.sendMessage(TextUtil.formatWithLiteral(player, raw, "%server%", resolvedServer));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!leaveOnly && args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return hubManager.getQueueManager().getAllowedServers().stream()
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        return Collections.emptyList();
    }
}
