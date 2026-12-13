package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.parkour.ParkourManager;
import dev.eychro.solarHub.module.spawn.SpawnManager;
import dev.eychro.solarHub.util.Permissions;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockType;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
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
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.Set;

public class WorldProtectionListener implements Listener {

    private final HubManager hubManager;
    private final NamespacedKey joinFireworkKey;
    private volatile FileConfiguration cachedConfigRef;
    private volatile Set<String> cachedDisabledWorlds = Set.of();

    public WorldProtectionListener(HubManager hubManager) {
        this.hubManager = hubManager;
        this.joinFireworkKey = new NamespacedKey(hubManager.getPlugin(), "solarhub_firework");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectedWorld(config, event.getBlock().getWorld())
                || !isProtectionEnabled(config, "disable-block-break")) {
            return;
        }
        if (canBuild(event.getPlayer(), config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectedWorld(config, event.getBlock().getWorld())
                || !isProtectionEnabled(config, "disable-block-place")) {
            return;
        }
        if (canBuild(event.getPlayer(), config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent byEntity
                && byEntity.getDamager() instanceof Firework firework
                && firework.getPersistentDataContainer().has(joinFireworkKey, PersistentDataType.BYTE)) {
            event.setCancelled(true);
            return;
        }
        if (hubManager.getCosmeticsManager().isPet(event.getEntity())) {
            event.setCancelled(true);
            return;
        }
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectedWorld(config, event.getEntity().getWorld())) {
            return;
        }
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
        if (!isProtectedWorld(config, player.getWorld())
                || !isProtectionEnabled(config, "disable-hunger")) {
            return;
        }
        event.setCancelled(true);
        player.setFoodLevel(20);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemDrop(PlayerDropItemEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        Player player = event.getPlayer();
        if (!isProtectedWorld(config, player.getWorld())
                || !isProtectionEnabled(config, "disable-item-drop")) {
            return;
        }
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
        if (!isProtectedWorld(config, player.getWorld())
                || !isProtectionEnabled(config, "disable-item-pickup")) {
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
        if (!isProtectedWorld(config, event.getWorld())
                || !isProtectionEnabled(config, "disable-weather-change")) {
            return;
        }
        if (event.toWeatherState()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onThunderChange(ThunderChangeEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getWorld())
                && isProtectionEnabled(config, "disable-weather-change")
                && event.toThunderState()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getPlayer().getWorld())
                && isProtectionEnabled(config, "disable-block-break")
                && !canBuild(event.getPlayer(), config)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        Player player = event.getPlayer();
        if (!isProtectedWorld(config, player.getWorld())
                || !isProtectionEnabled(config, "disable-interact")) {
            return;
        }
        if (canBuild(player, config) || hubManager.getCosmeticsManager().isPet(event.getRightClicked())) {
            return;
        }
        if (!(event.getRightClicked() instanceof Player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectedWorld(config, event.getEntity().getWorld())
                || !isProtectionEnabled(config, "disable-block-break")) {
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
        if (!isProtectedWorld(config, event.getEntity().getWorld())
                || !isProtectionEnabled(config, "disable-block-place")) {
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
        if (isProtectedWorld(config, event.getBlock().getWorld())
                && isProtectionEnabled(config, "disable-block-place")
                && !canBuild(event.getPlayer(), config)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getBlock().getWorld())
                && isProtectionEnabled(config, "disable-block-break")
                && !canBuild(event.getPlayer(), config)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectedWorld(config, event.getVehicle().getWorld())
                || !isProtectionEnabled(config, "disable-block-break")) {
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
        if (!isProtectedWorld(config, event.getVehicle().getWorld())
                || !isProtectionEnabled(config, "disable-block-break")) {
            return;
        }
        if (event.getAttacker() instanceof Player player && canBuild(player, config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getLocation().getWorld())
                && isProtectionEnabled(config, "disable-block-break")) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getBlock().getWorld())
                && isProtectionEnabled(config, "disable-block-break")) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectedWorld(config, event.getBlock().getWorld())
                || !isProtectionEnabled(config, "disable-block-place")) {
            return;
        }
        if (event.getPlayer() != null && canBuild(event.getPlayer(), config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getBlock().getWorld())
                && isProtectionEnabled(config, "disable-block-break")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLeavesDecay(LeavesDecayEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getBlock().getWorld())
                && isProtectionEnabled(config, "disable-leaves-decay")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockFade(BlockFadeEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getBlock().getWorld())
                && isProtectionEnabled(config, "disable-block-fade")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockSpread(BlockSpreadEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getBlock().getWorld())
                && isProtectionEnabled(config, "disable-block-spread")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockFromTo(BlockFromToEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (isProtectedWorld(config, event.getBlock().getWorld())
                && isProtectionEnabled(config, "disable-block-spread")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectedWorld(config, event.getBlock().getWorld())
                || !isProtectionEnabled(config, "disable-block-break")) {
            return;
        }
        if (event.getEntity() instanceof Player player && canBuild(player, config)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        ConfigManager config = hubManager.getConfigManager();
        if (!isProtectedWorld(config, event.getLocation().getWorld())
                || !isProtectionEnabled(config, "disable-mob-spawning")) {
            return;
        }
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();
        if (reason != CreatureSpawnEvent.SpawnReason.CUSTOM
                && reason != CreatureSpawnEvent.SpawnReason.COMMAND
                && reason != CreatureSpawnEvent.SpawnReason.SPAWNER_EGG) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockInteract(PlayerInteractEvent event) {
        Block clicked = event.getClickedBlock();
        if (clicked == null) {
            return;
        }
        ConfigManager config = hubManager.getConfigManager();
        Player player = event.getPlayer();
        if (!isProtectedWorld(config, clicked.getWorld())) {
            return;
        }
        if (event.getAction() == Action.PHYSICAL) {
            if (clicked.getType() == Material.FARMLAND
                    && isProtectionEnabled(config, "disable-block-break")
                    && !canBuild(player, config)) {
                event.setCancelled(true);
            }
            return;
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK
                && isProtectionEnabled(config, "disable-interact")
                && !canBuild(player, config)
                && isProtectedInteractiveBlock(clicked.getType())) {
            event.setUseInteractedBlock(Event.Result.DENY);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getFrom().getY() == event.getTo().getY()) {
            return;
        }
        SpawnManager spawnManager = hubManager.getSpawnManager();
        if (spawnManager.isTeleportOnVoidEnabled()
                && isProtectedWorld(hubManager.getConfigManager(), event.getTo().getWorld())
                && event.getTo().getY() <= spawnManager.getVoidYLevel()) {
            teleportFromVoid(event.getPlayer(), spawnManager);
        }
    }

    private void teleportFromVoid(Player player, SpawnManager spawnManager) {
        ParkourManager parkour = hubManager.getParkourManager();
        if (parkour.isInParkour(player) && parkour.teleportToCheckpoint(player)) {
            return;
        }
        spawnManager.teleportToSpawn(player);
    }

    private boolean isProtectedInteractiveBlock(Material type) {
        BlockType blockType = type.asBlockType();
        if (blockType == null || !blockType.isInteractable()) {
            return false;
        }
        String name = type.name();
        return !name.endsWith("_PRESSURE_PLATE") && !name.endsWith("_SIGN")
                && !name.endsWith("_HANGING_SIGN");
    }

    private boolean isProtectedWorld(ConfigManager config, World world) {
        if (world == null) {
            return false;
        }
        FileConfiguration cfg = config.getConfig();
        if (cfg != cachedConfigRef) {
            cachedDisabledWorlds = Set.copyOf(cfg.getStringList("world-protection.disabled-worlds"));
            cachedConfigRef = cfg;
        }
        return cachedDisabledWorlds.isEmpty() || !cachedDisabledWorlds.contains(world.getName());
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
