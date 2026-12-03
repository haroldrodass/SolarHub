package dev.eychro.solarHub.listener;

import de.oliver.fancynpcs.api.events.NpcInteractEvent;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class NpcListener implements Listener {

    private final HubManager hubManager;

    public NpcListener(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNpcInteract(NpcInteractEvent event) {
        if (!hubManager.getNpcManager().isEnabled()) {
            return;
        }
        String npcName = event.getNpc().getData().getName();
        String action = hubManager.getNpcManager().getNpcAction(npcName);
        if (action == null || action.isEmpty()) {
            return;
        }

        Player player = event.getPlayer();
        MessagesManager messages = hubManager.getMessagesManager();

        if (action.startsWith("MENU:")) {
            String menuId = action.substring("MENU:".length()).trim();
            if (!hubManager.getMenuManager().openMenuById(player, menuId)) {
                player.sendMessage(messages.get(player, "menu-not-found", "%prefix%&cNo se encontró el menú solicitado."));
                return;
            }
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            return;
        }

        if (action.startsWith("SERVER:")) {
            String server = action.substring("SERVER:".length()).trim();
            String raw = messages.getRaw(player, "server-connecting", "%prefix%&7Conectando a &#FCB75C%server%&7...")
                    .replace("%prefix%", messages.getPrefix(player))
                    .replace("%server%", server);
            player.sendMessage(TextUtil.format(player, raw));
            hubManager.getProxyService().connect(player, server);
            return;
        }

        if (action.startsWith("COMMAND:")) {
            String cmd = action.substring("COMMAND:".length()).trim();
            if (cmd.startsWith("/")) {
                cmd = cmd.substring(1);
            }
            if (!cmd.isEmpty()) {
                player.performCommand(cmd);
            }
            return;
        }

        if (!hubManager.getMenuManager().openMenuById(player, action)) {
            hubManager.getProxyService().connect(player, action);
        }
    }
}
