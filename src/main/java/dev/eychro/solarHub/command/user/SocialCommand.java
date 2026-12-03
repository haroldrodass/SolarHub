package dev.eychro.solarHub.command.user;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class SocialCommand implements CommandExecutor {

    private final HubManager hubManager;
    private final String socialKey;

    public SocialCommand(HubManager hubManager, String socialKey) {
        this.hubManager = hubManager;
        this.socialKey = socialKey;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        ConfigManager config = hubManager.getConfigManager();
        MessagesManager messages = hubManager.getMessagesManager();

        Player player = sender instanceof Player p ? p : null;

        if (!config.hasPermission(sender, "command-social", Permissions.COMMAND_SOCIAL)) {
            sender.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
            return true;
        }

        String url = config.getConfig().getString("social." + socialKey + ".url", "");
        if (url == null) {
            url = "";
        }
        String configFallbackMsg = config.getConfig().getString(
                "social." + socialKey + ".message",
                "%prefix%&7Visita nuestro enlace: &#FCB75C%url%"
        );
        String configFallbackHover = config.getConfig().getString(
                "social." + socialKey + ".hover",
                "&#FCB75C▶ Clic para abrir %url%"
        );
        String messageRaw = messages.getRaw(player, "social." + socialKey + ".message", configFallbackMsg);
        String hoverRaw = messages.getRaw(player, "social." + socialKey + ".hover", configFallbackHover);
        if (messageRaw == null) {
            messageRaw = "%prefix%&7Visita nuestro enlace: &#FCB75C%url%";
        }
        if (hoverRaw == null) {
            hoverRaw = "&#FCB75C▶ Clic para abrir %url%";
        }

        String formattedRaw = messageRaw
                .replace("%prefix%", messages.getPrefix(player))
                .replace("%url%", url);

        Component component = TextUtil.format(player, formattedRaw);
        if (url.startsWith("http://") || url.startsWith("https://")) {
            Component hover = TextUtil.format(player, hoverRaw.replace("%url%", url));
            component = component
                    .clickEvent(ClickEvent.openUrl(url))
                    .hoverEvent(HoverEvent.showText(hover));
        }

        sender.sendMessage(component);
        return true;
    }
}
