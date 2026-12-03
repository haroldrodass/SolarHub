package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.parkour.ParkourManager;
import dev.eychro.solarHub.module.spawn.SpawnManager;
import dev.eychro.solarHub.util.Permissions;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;

public class WorldProtectionListener implements Listener {

    private final HubManager hubManager;

    public WorldProtectionListener(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-block-break")) {
            return;
        }
        Player player = event.getPlayer();
        if (canBuild(player, config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-block-place")) {
            return;
        }
        Player player = event.getPlayer();
        if (canBuild(player, config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (hubManager.getCosmeticsManager().isPet(event.getEntity())) {
            event.setCancelled(true);
            return;
        }
        ConfigManager config = hubManager.getConfigManager();
        if (!(event.getEntity() instanceof Player player)) {
            if (isProtectionEnabled(config, "disable-damage")) {
                if (event instanceof EntityDamageByEntityEvent byEntity
                        && byEntity.getDamager() instanceof Player attacker
                        && canBuild(attacker, config)) {
                    return;
                }
                event.setCancelled(true);
            }
            return;
        }
        SpawnManager spawnManager = hubManager.getSpawnManager();

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID && spawnManager.isTeleportOnVoidEnabled()) {
            event.setCancelled(true);
            teleportFromVoid(player, spawnManager);
            return;
        }

        if (!isProtectionEnabled(config, "disable-damage")) {
            return;
        }
        if (config.hasPermission(player, "bypass-damage", Permissions.BYPASS_DAMAGE)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-hunger")) {
            return;
        }
        event.setCancelled(true);
        player.setFoodLevel(20);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemDrop(PlayerDropItemEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-item-drop")) {
            return;
        }
        Player player = event.getPlayer();
        if (isBuildMode(player) || config.hasPermission(player, "bypass-drop", Permissions.BYPASS_DROP)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-item-pickup")) {
            return;
        }
        if (isBuildMode(player) || config.hasPermission(player, "bypass-pickup", Permissions.BYPASS_PICKUP)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWeatherChange(WeatherChangeEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-weather-change")) {
            return;
        }
        if (event.toWeatherState()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onThunderChange(ThunderChangeEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectionEnabled(config, "disable-weather-change") && event.toThunderState()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectionEnabled(config, "disable-block-break") && !canBuild(event.getPlayer(), config)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-block-break")) {
            return;
        }
        if (event.getRemover() instanceof Player player && canBuild(player, config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-block-place")) {
            return;
        }
        Player player = event.getPlayer();
        if (player != null && canBuild(player, config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectionEnabled(config, "disable-block-place") && !canBuild(event.getPlayer(), config)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectionEnabled(config, "disable-block-break") && !canBuild(event.getPlayer(), config)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-block-break")) {
            return;
        }
        if (event.getAttacker() instanceof Player player && canBuild(player, config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVehicleDestroy(VehicleDestroyEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-block-break")) {
            return;
        }
        if (event.getAttacker() instanceof Player player && canBuild(player, config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (isProtectionEnabled(hubManager.getConfigManager(), "disable-block-break")) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (isProtectionEnabled(hubManager.getConfigManager(), "disable-block-break")) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectionEnabled(config, "disable-block-place")) {
            return;
        }
        if (event.getPlayer() != null && canBuild(event.getPlayer(), config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent event) {
        if (isProtectionEnabled(hubManager.getConfigManager(), "disable-block-break")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCropTrample(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL || event.getClickedBlock() == null) {
            return;
        }
        if (event.getClickedBlock().getType() == Material.FARMLAND
                && isProtectionEnabled(hubManager.getConfigManager(), "disable-block-break")
                && !canBuild(event.getPlayer(), hubManager.getConfigManager())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getFrom().getY() == event.getTo().getY()) {
            return;
        }
        SpawnManager spawnManager = hubManager.getSpawnManager();
        if (spawnManager.isTeleportOnVoidEnabled() && event.getTo().getY() <= spawnManager.getVoidYLevel()) {
            teleportFromVoid(event.getPlayer(), spawnManager);
        }
    }

    private void teleportFromVoid(Player player, SpawnManager spawnManager) {
        ParkourManager parkour = hubManager.getParkourManager();
        if (parkour.isInParkour(player)) {
            Location checkpoint = parkour.getCheckpoint(player);
            if (checkpoint != null) {
                player.setFallDistance(0.0f);
                player.teleport(checkpoint.add(0.5, 0.2, 0.5));
                return;
            }
        }
        spawnManager.teleportToSpawn(player);
    }

    private boolean isProtectionEnabled(ConfigManager config, String key) {
        return config.isModuleEnabled("world-protection")
                && config.getConfig().getBoolean("world-protection." + key, true);
    }

    private boolean canBuild(Player player, ConfigManager config) {
        return isBuildMode(player) || config.hasPermission(player, "bypass-build", Permissions.BYPASS_BUILD);
    }

    private boolean isBuildMode(Player player) {
        HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
        return hubPlayer != null && hubPlayer.isBuildMode();
    }
}
