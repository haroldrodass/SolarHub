package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.parkour.ParkourManager;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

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
                enforceParkourState(player, messages);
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
            restoreMovementAfterParkour(player);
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

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        if (!hubManager.getParkourManager().isInParkour(player)) {
            return;
        }
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
            return;
        }
        event.setCancelled(true);
        player.setFlying(false);
        player.setAllowFlight(false);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onToggleGlide(EntityToggleGlideEvent event) {
        if (event.isGliding() && event.getEntity() instanceof Player player
                && hubManager.getParkourManager().isInParkour(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        ParkourManager parkour = hubManager.getParkourManager();
        if (!parkour.isInParkour(player) || parkour.isCheckpointTeleporting(player.getUniqueId())) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to != null && from.getWorld().equals(to.getWorld()) && from.distanceSquared(to) < 4.0) {
            return;
        }
        parkour.reset(player);
        restoreMovementAfterParkour(player);
        player.sendMessage(hubManager.getMessagesManager().get(
                player, "parkour-cancelled-teleport", "%prefix%&cTu carrera de parkour fue cancelada al teletransportarte."));
    }

    private void enforceParkourState(Player player, MessagesManager messages) {
        if (player.isInsideVehicle()) {
            player.leaveVehicle();
        }
        hubManager.getCosmeticsManager().dismountPet(player);

        if (player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR) {
            player.setFlying(false);
            player.setAllowFlight(false);
        }

        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.JUMP_BOOST);

        ItemStack chest = player.getInventory().getChestplate();
        if (chest != null && chest.getType() == Material.ELYTRA) {
            player.setGliding(false);
            HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
            if (!hubManager.getCosmeticsManager().restoreSuitChestplate(player, hubPlayer, messages)) {
                player.getInventory().setChestplate(null);
            }
        }
    }

    private void restoreMovementAfterParkour(Player player) {
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
            return;
        }
        ConfigManager config = hubManager.getConfigManager();
        HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
        if (hubPlayer != null && hubPlayer.isFlying()
                && config.hasPermission(player, "command-fly", Permissions.COMMAND_FLY)) {
            player.setAllowFlight(true);
            return;
        }
        boolean canDoubleJump = (hubPlayer == null || hubPlayer.isDoubleJumpEnabled())
                && config.isModuleEnabled("double-jump")
                && config.hasPermission(player, "doublejump-use", Permissions.DOUBLE_JUMP_USE);
        player.setAllowFlight(canDoubleJump);
    }
}
