package dev.eychro.solarHub.command.user;

import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class QueueCommand implements CommandExecutor {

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

        String server = args[0];
        if (hubManager.getQueueManager().joinQueue(player, server)) {
            int pos = hubManager.getQueueManager().getPosition(player, server);
            String raw = messages.getRaw(player, "queue-joined", "%prefix%&aEntraste a la cola de &#FCB75C%server% &7(Posición: &f#%pos%&7).")
                    .replace("%prefix%", messages.getPrefix(player))
                    .replace("%server%", server)
                    .replace("%pos%", String.valueOf(pos));
            player.sendMessage(TextUtil.format(player, raw));
        } else {
            String raw = messages.getRaw(player, "queue-already", "%prefix%&eYa estás en la cola de &#FCB75C%server%&e.")
                    .replace("%prefix%", messages.getPrefix(player))
                    .replace("%server%", server);
            player.sendMessage(TextUtil.format(player, raw));
        }
        return true;
    }
}
