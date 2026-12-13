package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TaskUtil;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DoubleJumpListener implements Listener {

    private final HubManager hubManager;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public DoubleJumpListener(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (canDoubleJump(player)) {
            player.setAllowFlight(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (player.getAllowFlight() || !event.hasChangedPosition()) {
            return;
        }
        if (!canDoubleJump(player) || isFlyingMode(player)) {
            return;
        }
        Location to = event.getTo();
        int blockX = to.getBlockX();
        int blockZ = to.getBlockZ();
        if (!to.getWorld().isChunkLoaded(blockX >> 4, blockZ >> 4)) {
            return;
        }
        boolean onSolidGround = !to.getWorld()
                .getBlockAt(blockX, (int) Math.floor(to.getY() - 0.1), blockZ)
                .isPassable();
        if (onSolidGround) {
            long expiresAt = cooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (System.currentTimeMillis() >= expiresAt) {
                player.setAllowFlight(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        if (!canDoubleJump(player) || isFlyingMode(player)) {
            return;
        }

        event.setCancelled(true);
        player.setAllowFlight(false);
        player.setFlying(false);

        ConfigManager config = hubManager.getConfigManager();
        long cooldownSeconds = config.getConfig().getLong("double-jump.cooldown-seconds", 1L);
        long now = System.currentTimeMillis();
        if (now < cooldowns.getOrDefault(player.getUniqueId(), 0L)) {
            return;
        }
        cooldowns.put(player.getUniqueId(), now + (cooldownSeconds * 1000L));

        double horizontal = config.getConfig().getDouble("double-jump.velocity-horizontal", 1.2);
        double vertical = config.getConfig().getDouble("double-jump.velocity-vertical", 0.85);
        Vector velocity = player.getLocation().getDirection().multiply(horizontal).setY(vertical);
        player.setVelocity(velocity);

        String soundName = config.getConfig().getString("double-jump.sound", "ENTITY_BAT_TAKEOFF");
        SoundUtil.play(player, soundName, 0.8f, 1.2f);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        GameMode next = event.getNewGameMode();
        if (next == GameMode.CREATIVE || next == GameMode.SPECTATOR) {
            return;
        }
        Player player = event.getPlayer();
        TaskUtil.runLater(hubManager.getPlugin(), () -> {
            if (!player.isOnline()) {
                return;
            }
            if (isFlyingMode(player) && hubManager.getConfigManager().hasPermission(player, "command-fly", Permissions.COMMAND_FLY)) {
                player.setAllowFlight(true);
            } else if (canDoubleJump(player)) {
                player.setAllowFlight(true);
            }
        }, 1L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    private boolean canDoubleJump(Player player) {
        ConfigManager config = hubManager.getConfigManager();
        if (!config.isModuleEnabled("double-jump")) {
            return false;
        }
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
            return false;
        }
        if (hubManager.getParkourManager().isInParkour(player)) {
            return false;
        }
        HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
        if (hubPlayer != null && !hubPlayer.isDoubleJumpEnabled()) {
            return false;
        }
        return config.hasPermission(player, "doublejump-use", Permissions.DOUBLE_JUMP_USE);
    }

    private boolean isFlyingMode(Player player) {
        HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
        return hubPlayer != null && hubPlayer.isFlying();
    }
}
