package dev.eychro.solarHub.listener;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TaskUtil;
import dev.eychro.solarHub.util.TextUtil;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.time.Duration;
import java.util.Locale;

public class PlayerJoinQuitListener implements Listener {

    private final HubManager hubManager;
    private final NamespacedKey joinFireworkKey;

    public PlayerJoinQuitListener(HubManager hubManager) {
        this.hubManager = hubManager;
        this.joinFireworkKey = new NamespacedKey(hubManager.getPlugin(), "solarhub_firework");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAsyncPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            hubManager.getPlayerDataService().preload(event.getUniqueId());
        } else {
            hubManager.getPlayerDataService().remove(event.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConnectionClose(PlayerConnectionCloseEvent event) {
        if (Bukkit.getPlayer(event.getPlayerUniqueId()) == null) {
            hubManager.getPlayerDataService().remove(event.getPlayerUniqueId());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        ConfigManager config = hubManager.getConfigManager();
        MessagesManager messages = hubManager.getMessagesManager();

        HubPlayer hubPlayer = hubManager.getPlayerDataService().getOrCreate(player);

        String joinMsg = messages.getRaw(player, "join-message", "");
        if (joinMsg == null || joinMsg.isEmpty() || config.hasPermission(player, "join-silent", Permissions.JOIN_SILENT)) {
            event.joinMessage(null);
        } else {
            event.joinMessage(messages.get(player, "join-message", ""));
        }

        applyJoinSettings(player, config, false);

        if (hubPlayer.isFlying() && config.hasPermission(player, "command-fly", Permissions.COMMAND_FLY)) {
            player.setAllowFlight(true);
            player.setFlying(true);
        }

        hubManager.getHotbarManager().giveItems(player);
        hubManager.getVisibilityManager().applyVisibility(player);
        hubManager.getVisibilityManager().applyToAll(player);

        Runnable finalizeAtLocation = () -> {
            if (!player.isOnline()) {
                return;
            }
            if (config.getConfig().getBoolean("join.firework.enabled", true)
                    && config.hasPermission(player, "join-firework", Permissions.JOIN_FIREWORK)) {
                spawnJoinFirework(player, config);
            }
            hubManager.getCosmeticsManager().restorePlayer(player, hubPlayer, messages);
            if (config.hasPermission(player, "scoreboard-view", Permissions.SCOREBOARD_VIEW)) {
                hubManager.getScoreboardManager().createBoard(player);
            }
            if (config.hasPermission(player, "tablist-view", Permissions.TABLIST_VIEW)) {
                hubManager.getTablistManager().applyPlayer(player);
            }
        };

        if (hubManager.getSpawnManager().isEnabled()
                && config.getConfig().getBoolean("join.teleport-to-spawn", true)
                && hubManager.getSpawnManager().getSpawnLocation() != null) {
            hubManager.getSpawnManager().teleportToSpawnAsync(player).thenAccept(ok ->
                    TaskUtil.runSync(hubManager.getPlugin(), finalizeAtLocation));
        } else {
            finalizeAtLocation.run();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        MessagesManager messages = hubManager.getMessagesManager();

        String quitMsg = messages.getRaw(player, "quit-message", "");
        if (quitMsg == null || quitMsg.isEmpty() || hubManager.getConfigManager().hasPermission(player, "join-silent", Permissions.JOIN_SILENT)) {
            event.quitMessage(null);
        } else {
            event.quitMessage(messages.get(player, "quit-message", ""));
        }

        hubManager.getScoreboardManager().removeBoard(player);
        hubManager.getTablistManager().removePlayer(player);
        hubManager.getCosmeticsManager().clearPlayer(player);
        hubManager.getParkourManager().reset(player);
        hubManager.getQueueManager().leaveAll(player);
        hubManager.getPlayerDataService().saveAndRemove(player.getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        hubManager.getScoreboardManager().handleWorldChange(player);
        hubManager.getTablistManager().handleWorldChange(player);
        hubManager.getCosmeticsManager().handleWorldChange(player);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        event.deathMessage(null);
        if (hubManager.getHotbarManager().isEnabled()) {
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
        hubManager.getParkourManager().reset(player);
        hubManager.getCosmeticsManager().clearPlayer(player);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (hubManager.getSpawnManager().isEnabled()) {
            Location spawn = hubManager.getSpawnManager().getSpawnLocation();
            if (spawn != null) {
                event.setRespawnLocation(spawn);
            }
        }
        TaskUtil.runLater(hubManager.getPlugin(), () -> {
            if (player.isOnline()) {
                HubPlayer hubPlayer = hubManager.getPlayerDataService().get(player.getUniqueId());
                if (hubPlayer == null || !hubPlayer.isBuildMode()) {
                    hubManager.getHotbarManager().giveItems(player);
                }
                if (hubPlayer != null) {
                    hubManager.getCosmeticsManager().restorePlayer(player, hubPlayer, hubManager.getMessagesManager());
                    ConfigManager config = hubManager.getConfigManager();
                    if (hubPlayer.isFlying() && config.hasPermission(player, "command-fly", Permissions.COMMAND_FLY)) {
                        player.setAllowFlight(true);
                        player.setFlying(true);
                    } else if (hubPlayer.isDoubleJumpEnabled()
                            && config.isModuleEnabled("double-jump")
                            && !hubManager.getParkourManager().isInParkour(player)
                            && config.hasPermission(player, "doublejump-use", Permissions.DOUBLE_JUMP_USE)) {
                        player.setAllowFlight(true);
                    }
                }
                hubManager.getScoreboardManager().handleWorldChange(player);
                hubManager.getTablistManager().handleWorldChange(player);
            }
        }, 1L);
    }

    private void applyJoinSettings(Player player, ConfigManager config, boolean includeFirework) {
        String gamemodeName = config.getJoinGamemode();
        if (gamemodeName != null && !gamemodeName.isEmpty()) {
            try {
                player.setGameMode(GameMode.valueOf(gamemodeName.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (config.isClearInventoryOnJoin()) {
            player.getInventory().clear();
        }

        if (config.isHealOnJoin()) {
            AttributeInstance maxHealthAttr = player.getAttribute(Attribute.MAX_HEALTH);
            double maxHealth = maxHealthAttr != null ? maxHealthAttr.getValue() : 20.0;
            player.setHealth(maxHealth);
        }

        if (config.isFeedOnJoin()) {
            player.setFoodLevel(20);
            player.setSaturation(20.0f);
        }

        if (config.isJoinTitleEnabled()) {
            Title.Times times = Title.Times.times(
                    Duration.ofMillis(config.getJoinTitleFadeIn() * 50L),
                    Duration.ofMillis(config.getJoinTitleStay() * 50L),
                    Duration.ofMillis(config.getJoinTitleFadeOut() * 50L)
            );
            player.showTitle(Title.title(
                    TextUtil.format(player, config.getJoinTitle()),
                    TextUtil.format(player, config.getJoinSubtitle()),
                    times
            ));
        }

        if (config.isJoinSoundEnabled()) {
            SoundUtil.play(player, config.getJoinSoundName(), config.getJoinSoundVolume(), config.getJoinSoundPitch());
        }

        if (config.getConfig().getBoolean("join.actionbar.enabled", true)) {
            String actionBarRaw = hubManager.getMessagesManager().getRaw(player, "join-actionbar",
                    config.getConfig().getString("join.actionbar.message", "&#FCB75C%brand% &8| &7¡Bienvenido &f%player%&7!"));
            if (actionBarRaw != null && !actionBarRaw.isEmpty()) {
                player.sendActionBar(TextUtil.format(player, actionBarRaw));
            }
        }

        if (config.getConfig().getBoolean("join.motd.enabled", true)) {
            java.util.List<String> motdLines = hubManager.getMessagesManager().getRawList(
                    player, "join-motd", config.getConfig().getStringList("join.motd.lines"));
            for (String line : motdLines) {
                player.sendMessage(TextUtil.format(player, line));
            }
        }

        if (includeFirework && config.getConfig().getBoolean("join.firework.enabled", true)
                && config.hasPermission(player, "join-firework", Permissions.JOIN_FIREWORK)) {
            spawnJoinFirework(player, config);
        }
    }

    private void spawnJoinFirework(Player player, ConfigManager config) {
        if (player.getWorld() == null) {
            return;
        }
        int power = Math.clamp(config.getConfig().getInt("join.firework.power", 1), 0, 3);
        player.getWorld().spawn(player.getLocation().add(0.0, 0.5, 0.0), Firework.class, fw -> {
            fw.getPersistentDataContainer().set(joinFireworkKey, PersistentDataType.BYTE, (byte) 1);
            FireworkMeta meta = fw.getFireworkMeta();
            meta.setPower(power);
            meta.addEffect(FireworkEffect.builder()
                    .with(FireworkEffect.Type.STAR)
                    .withColor(Color.fromRGB(252, 183, 92), Color.WHITE)
                    .withFade(Color.YELLOW)
                    .trail(true)
                    .flicker(true)
                    .build());
            fw.setFireworkMeta(meta);
        });
    }
}
