package dev.eychro.solarHub.listener;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.gui.Menu;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.hotbar.HotbarItem;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HotbarListener implements Listener {

    private final HubManager hubManager;
    private final NamespacedKey pearlKey;
    private final Map<UUID, Long> pearlCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> grappleCooldowns = new ConcurrentHashMap<>();
    private final Set<UUID> activePearlRiders = ConcurrentHashMap.newKeySet();
    private final Set<UUID> activeSpeedGadgets = ConcurrentHashMap.newKeySet();

    public HotbarListener(HubManager hubManager) {
        this.hubManager = hubManager;
        this.pearlKey = new NamespacedKey(hubManager.getPlugin(), "solarhub_pearl");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!hubManager.getHotbarManager().isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (isBuildMode(player)) {
            return;
        }

        HotbarItem item = hubManager.getHotbarManager().getItemFromStack(event.getItem());
        if (item == null) {
            return;
        }
        if ("GADGET:GRAPPLE".equalsIgnoreCase(item.getAction())) {
            return;
        }

        event.setCancelled(true);
        executeAction(player, item.getAction());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGrapple(PlayerFishEvent event) {
        Player player = event.getPlayer();
        if (!hubManager.getHotbarManager().isEnabled() || isBuildMode(player)) {
            return;
        }
        HotbarItem item = hubManager.getHotbarManager().getItemFromStack(player.getInventory().getItemInMainHand());
        if (item == null || !"GADGET:GRAPPLE".equalsIgnoreCase(item.getAction())) {
            return;
        }
        if (hubManager.getParkourManager().isInParkour(player)) {
            event.setCancelled(true);
            return;
        }
        if (!hubManager.getConfigManager().hasPermission(player, "gadget-grapple", Permissions.GADGET_GRAPPLE)) {
            event.setCancelled(true);
            player.sendMessage(hubManager.getMessagesManager().get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
            return;
        }
        if (event.getState() == PlayerFishEvent.State.REEL_IN
                || event.getState() == PlayerFishEvent.State.IN_GROUND
                || event.getState() == PlayerFishEvent.State.CAUGHT_ENTITY) {
            long cooldownMs = Math.max(0L, hubManager.getConfigManager().getConfig().getLong("gadgets.grapple.cooldown-ms", 1500L));
            long now = System.currentTimeMillis();
            long expiresAt = grappleCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (cooldownMs > 0L && now < expiresAt) {
                return;
            }
            if (cooldownMs > 0L) {
                grappleCooldowns.put(player.getUniqueId(), now + cooldownMs);
            }
            Vector pull = event.getHook().getLocation().toVector()
                    .subtract(player.getLocation().toVector())
                    .multiply(0.32);
            double maxSpeed = Math.max(0.5, hubManager.getConfigManager().getConfig().getDouble("gadgets.grapple.max-speed", 2.4));
            if (pull.lengthSquared() > maxSpeed * maxSpeed) {
                pull.normalize().multiply(maxSpeed);
            }
            pull.setY(Math.clamp(pull.getY() + 0.35, 0.45, 1.35));
            player.setVelocity(pull);
            SoundUtil.play(player, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.8f, 1.3f);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getInventory().getHolder(false) instanceof Menu) {
            return;
        }
        if (!hubManager.getHotbarManager().isEnabled() || isBuildMode(player)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getInventory().getHolder(false) instanceof Menu) {
            return;
        }
        if (!hubManager.getHotbarManager().isEnabled() || isBuildMode(player)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        if (!hubManager.getHotbarManager().isEnabled() || isBuildMode(event.getPlayer())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPearlHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof EnderPearl pearl)) {
            return;
        }
        if (!pearl.getPersistentDataContainer().has(pearlKey, PersistentDataType.BYTE)) {
            return;
        }
        event.setCancelled(true);
        for (Entity passenger : pearl.getPassengers()) {
            pearl.removePassenger(passenger);
            if (passenger instanceof Player player) {
                activePearlRiders.remove(player.getUniqueId());
                player.setFallDistance(0.0f);
            }
        }
        pearl.remove();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPearlDismount(EntityDismountEvent event) {
        if (!(event.getDismounted() instanceof EnderPearl pearl)) {
            return;
        }
        if (!pearl.getPersistentDataContainer().has(pearlKey, PersistentDataType.BYTE)) {
            return;
        }
        if (event.getEntity() instanceof Player player) {
            activePearlRiders.remove(player.getUniqueId());
            player.setFallDistance(0.0f);
        }
        pearl.remove();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPearlTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) {
            return;
        }
        if (activePearlRiders.remove(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        pearlCooldowns.remove(player.getUniqueId());
        grappleCooldowns.remove(player.getUniqueId());
        activePearlRiders.remove(player.getUniqueId());
        if (activeSpeedGadgets.remove(player.getUniqueId())) {
            player.removePotionEffect(PotionEffectType.SPEED);
            player.removePotionEffect(PotionEffectType.JUMP_BOOST);
        }
        if (player.getVehicle() instanceof EnderPearl pearl
                && pearl.getPersistentDataContainer().has(pearlKey, PersistentDataType.BYTE)) {
            pearl.removePassenger(player);
            pearl.remove();
        }
    }

    private void executeAction(Player player, String action) {
        if (action == null || action.isEmpty()) {
            return;
        }
        MessagesManager messages = hubManager.getMessagesManager();

        if (action.equalsIgnoreCase("HUB_PEARL")) {
            launchHubPearl(player);
            return;
        }

        if (action.equalsIgnoreCase("GADGET:SPEED")) {
            if (hubManager.getParkourManager().isInParkour(player)) {
                player.sendMessage(messages.get(player, "parkour-action-blocked", "%prefix%&cNo puedes usar gadgets durante el parkour."));
                return;
            }
            if (!hubManager.getConfigManager().hasPermission(player, "gadget-speed", Permissions.GADGET_SPEED)) {
                player.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return;
            }
            if (player.hasPotionEffect(PotionEffectType.SPEED)) {
                activeSpeedGadgets.remove(player.getUniqueId());
                player.removePotionEffect(PotionEffectType.SPEED);
                player.removePotionEffect(PotionEffectType.JUMP_BOOST);
                player.sendMessage(messages.get(player, "gadget-speed-off", "%prefix%&cVelocidad desactivada."));
            } else {
                activeSpeedGadgets.add(player.getUniqueId());
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 1, false, false, false));
                player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, PotionEffect.INFINITE_DURATION, 0, false, false, false));
                player.sendMessage(messages.get(player, "gadget-speed-on", "%prefix%&aVelocidad activada."));
            }
            SoundUtil.play(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.3f);
            return;
        }

        if (action.equalsIgnoreCase("GADGET:ELYTRA")) {
            if (hubManager.getParkourManager().isInParkour(player)) {
                player.sendMessage(messages.get(player, "parkour-action-blocked", "%prefix%&cNo puedes usar gadgets durante el parkour."));
                return;
            }
            if (!hubManager.getConfigManager().hasPermission(player, "gadget-elytra", Permissions.GADGET_ELYTRA)) {
                player.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
                return;
            }
            ItemStack chest = player.getInventory().getChestplate();
            if (chest != null && chest.getType() == Material.ELYTRA) {
                player.setGliding(false);
                HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
                if (!hubManager.getCosmeticsManager().restoreSuitChestplate(player, hubPlayer, messages)) {
                    player.getInventory().setChestplate(null);
                }
                player.sendMessage(messages.get(player, "gadget-elytra-off", "%prefix%&cElytra guardada."));
            } else {
                player.getInventory().setChestplate(new ItemStack(Material.ELYTRA));
                player.setVelocity(player.getLocation().getDirection().multiply(0.9).setY(1.1));
                player.sendMessage(messages.get(player, "gadget-elytra-on", "%prefix%&a¡Elytra equipada! Impulsado al aire."));
            }
            SoundUtil.play(player, Sound.ITEM_ARMOR_EQUIP_ELYTRA, 0.8f, 1.1f);
            return;
        }

        if (action.startsWith("MENU:")) {
            String menuId = action.substring("MENU:".length()).trim();
            if (!hubManager.getMenuManager().openMenuById(player, menuId)) {
                player.sendMessage(messages.get(player, "menu-not-found", "%prefix%&cNo se encontró el menú solicitado."));
                return;
            }
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            return;
        }

        if (action.equalsIgnoreCase("VISIBILITY_TOGGLE")) {
            HubPlayer.VisibilityMode mode = hubManager.getVisibilityManager().cycleVisibility(player);
            hubManager.getPlayerDataService().save(hubManager.getPlayerDataService().get(player.getUniqueId()));
            hubManager.getHotbarManager().updateVisibilityItem(player, mode);
            SoundUtil.play(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.3f);
            switch (mode) {
                case ALL -> player.sendMessage(messages.get(player, "visibility-all", "%prefix%&aAhora ves a todos los jugadores."));
                case STAFF -> player.sendMessage(messages.get(player, "visibility-staff", "%prefix%&eAhora solo ves al Staff."));
                case NONE -> player.sendMessage(messages.get(player, "visibility-none", "%prefix%&cHas ocultado a todos los jugadores."));
            }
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
        }
    }

    private void launchHubPearl(Player player) {
        ConfigManager config = hubManager.getConfigManager();
        MessagesManager messages = hubManager.getMessagesManager();

        if (!config.isModuleEnabled("hub-pearl") || hubManager.getParkourManager().isInParkour(player)) {
            return;
        }
        if (!config.hasPermission(player, "hubpearl-use", Permissions.HUB_PEARL_USE)) {
            player.sendMessage(messages.get(player, "no-permission", "%prefix%&cNo tienes permisos para usar este comando."));
            return;
        }

        long cooldownSeconds = config.getConfig().getLong("hub-pearl.cooldown-seconds", 3L);
        long now = System.currentTimeMillis();
        long expiresAt = pearlCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (cooldownSeconds > 0 && now < expiresAt) {
            long remaining = Math.max(1L, (expiresAt - now + 999L) / 1000L);
            String raw = messages.getRaw(player, "pearl-cooldown", "%prefix%&cEspera &f%time%s &cpara volver a usar la perla.")
                    .replace("%prefix%", messages.getPrefix(player))
                    .replace("%time%", String.valueOf(remaining));
            player.sendMessage(TextUtil.format(player, raw));
            return;
        }
        if (cooldownSeconds > 0) {
            pearlCooldowns.put(player.getUniqueId(), now + (cooldownSeconds * 1000L));
        }

        double multiplier = config.getConfig().getDouble("hub-pearl.velocity-multiplier", 1.35);
        EnderPearl pearl = player.launchProjectile(EnderPearl.class);
        pearl.getPersistentDataContainer().set(pearlKey, PersistentDataType.BYTE, (byte) 1);
        pearl.setVelocity(pearl.getVelocity().multiply(multiplier));
        activePearlRiders.add(player.getUniqueId());
        pearl.addPassenger(player);

        String soundName = config.getConfig().getString("hub-pearl.sound", "entity.ender_pearl.throw");
        SoundUtil.play(player, soundName, 0.8f, 1.1f);
    }

    private boolean isBuildMode(Player player) {
        HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
        return hubPlayer != null && hubPlayer.isBuildMode();
    }
}
