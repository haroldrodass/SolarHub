package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.TextUtil;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChatListener implements Listener {

    private final HubManager hubManager;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public ChatListener(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!config.isModuleEnabled("chat")) {
            return;
        }

        Player player = event.getPlayer();
        MessagesManager messages = hubManager.getMessagesManager();

        if (hubManager.getModerationManager().isChatMuted()
                && !config.hasPermission(player, "bypass-chat", Permissions.BYPASS_CHAT)) {
            player.sendMessage(messages.get(player, "chat-muted", "%prefix%&cEl chat del Hub está silenciado actualmente."));
            event.setCancelled(true);
            return;
        }

        int cooldownSeconds = config.getConfig().getInt("chat.cooldown-seconds", 2);
        if (cooldownSeconds > 0 && !config.hasPermission(player, "bypass-chat", Permissions.BYPASS_CHAT)) {
            long now = System.currentTimeMillis();
            long expiresAt = cooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now < expiresAt) {
                long remaining = Math.max(1L, (expiresAt - now + 999L) / 1000L);
                String raw = messages.getRaw(player, "chat-cooldown", "%prefix%&cEspera &f%time%s &cantes de volver a escribir.")
                        .replace("%prefix%", messages.getPrefix(player))
                        .replace("%time%", String.valueOf(remaining));
                player.sendMessage(TextUtil.format(player, raw));
                event.setCancelled(true);
                return;
            }
            cooldowns.put(player.getUniqueId(), now + (cooldownSeconds * 1000L));
        }

        String format = config.getConfig().getString("chat.format", "%lp_prefix%&7%player% &8» &f%message%");
        String plainMessage = PlainTextComponentSerializer.plainText().serialize(event.message());

        Component formatted = TextUtil.format(player, format)
                .replaceText(builder -> builder
                        .matchLiteral("%message%")
                        .replacement(Component.text(plainMessage)));

        event.renderer(ChatRenderer.viewerUnaware((source, sourceDisplayName, message) -> formatted));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }
}
