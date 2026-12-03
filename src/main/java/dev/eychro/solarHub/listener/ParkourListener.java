package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.module.parkour.ParkourManager;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.Locale;

public class ParkourListener implements Listener {

    private final HubManager hubManager;

    public ParkourListener(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlate(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL || event.getClickedBlock() == null) {
            return;
        }
        ParkourManager parkour = hubManager.getParkourManager();
        if (!parkour.isEnabled()) {
            return;
        }

        Player player = event.getPlayer();
        Location blockLoc = event.getClickedBlock().getLocation();
        MessagesManager messages = hubManager.getMessagesManager();

        if (parkour.isStartLocation(blockLoc)) {
            if (!parkour.isInParkour(player)) {
                parkour.start(player, blockLoc);
                if (player.getGameMode() != org.bukkit.GameMode.CREATIVE && player.getGameMode() != org.bukkit.GameMode.SPECTATOR) {
                    player.setFlying(false);
                    player.setAllowFlight(false);
                }
                SoundUtil.play(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
                player.sendMessage(messages.get(player, "parkour-started", "%prefix%&a¡Parkour iniciado! &7Buena suerte."));
            }
            return;
        }

        if (parkour.isInParkour(player) && parkour.isCheckpointLocation(blockLoc)) {
            if (parkour.setCheckpoint(player, blockLoc)) {
                SoundUtil.play(player, Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.5f);
                player.sendMessage(messages.get(player, "parkour-checkpoint", "%prefix%&a¡Checkpoint guardado!"));
            }
            return;
        }

        if (parkour.isInParkour(player) && parkour.isEndLocation(blockLoc)) {
            long elapsedMs = parkour.finish(player);
            if (elapsedMs >= 0L) {
                String formattedTime = ParkourManager.formatTime(elapsedMs);
                boolean newRecord = parkour.recordTime(player, elapsedMs);
                SoundUtil.play(player, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
                String key = newRecord ? "parkour-new-record" : "parkour-finished";
                String def = newRecord
                        ? "%prefix%&6&l¡NUEVO RÉCORD! &aCompletaste el parkour en &#FCB75C%time%s&a!"
                        : "%prefix%&a¡Completaste el parkour en &#FCB75C%time%s&a!";
                String raw = messages.getRaw(player, key, def)
                        .replace("%prefix%", messages.getPrefix(player))
                        .replace("%time%", formattedTime);
                player.sendMessage(TextUtil.format(player, raw));
            }
        }
    }
}
