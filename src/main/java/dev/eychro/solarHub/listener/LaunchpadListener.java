package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.SoundUtil;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LaunchpadListener implements Listener {

    private static final long LAUNCH_COOLDOWN_MS = 500L;

    private final HubManager hubManager;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public LaunchpadListener(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStep(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL || event.getClickedBlock() == null) {
            return;
        }
        ConfigManager config = hubManager.getConfigManager();
        if (!config.isModuleEnabled("launchpad")) {
            return;
        }

        String plateName = config.getConfig().getString("launchpad.plate-type", "HEAVY_WEIGHTED_PRESSURE_PLATE");
        Material plateType = plateName != null ? Material.matchMaterial(plateName) : null;
        Block plate = event.getClickedBlock();
        if (plateType == null || plate.getType() != plateType) {
            return;
        }

        String blockName = config.getConfig().getString("launchpad.block-type", "SLIME_BLOCK");
        Material blockType = blockName != null ? Material.matchMaterial(blockName) : null;
        if (blockType == null || plate.getRelative(BlockFace.DOWN).getType() != blockType) {
            return;
        }

        Player player = event.getPlayer();
        if (!config.hasPermission(player, "launchpad-use", Permissions.LAUNCHPAD_USE)) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now < cooldowns.getOrDefault(player.getUniqueId(), 0L)) {
            event.setCancelled(true);
            return;
        }
        cooldowns.put(player.getUniqueId(), now + LAUNCH_COOLDOWN_MS);

        event.setCancelled(true);
        double horizontal = config.getConfig().getDouble("launchpad.velocity-horizontal", 2.0);
        double vertical = config.getConfig().getDouble("launchpad.velocity-vertical", 1.0);
        Vector velocity = player.getLocation().getDirection().setY(0.0);
        if (velocity.lengthSquared() > 0.0) {
            velocity.normalize().multiply(horizontal);
        }
        velocity.setY(vertical);
        player.setVelocity(velocity);

        String soundName = config.getConfig().getString("launchpad.sound", "entity.firework_rocket.launch");
        SoundUtil.play(player, soundName, 0.8f, 1.1f);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }
}
