package dev.eychro.solarHub.module.visibility;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.cosmetics.CosmeticsManager;
import dev.eychro.solarHub.service.PlayerDataService;
import dev.eychro.solarHub.util.Permissions;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class VisibilityManager implements Module {

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final PlayerDataService playerDataService;
    private CosmeticsManager cosmeticsManager;

    public VisibilityManager(SolarHub plugin, ConfigManager configManager, PlayerDataService playerDataService) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.playerDataService = playerDataService;
    }

    public void setCosmeticsManager(CosmeticsManager cosmeticsManager) {
        this.cosmeticsManager = cosmeticsManager;
    }

    @Override
    public String getName() {
        return "Visibility";
    }

    @Override
    public void enable() {
        if (!isEnabled()) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            applyVisibility(player);
        }
    }

    @Override
    public void disable() {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : Bukkit.getOnlinePlayers()) {
                if (!viewer.equals(target)) {
                    viewer.showPlayer(plugin, target);
                    updatePetVisibility(viewer, target, true);
                }
            }
        }
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("visibility");
    }

    public HubPlayer.VisibilityMode cycleVisibility(Player player) {
        HubPlayer hubPlayer = playerDataService.getOrCreate(player);
        HubPlayer.VisibilityMode next = switch (hubPlayer.getVisibilityMode()) {
            case ALL -> HubPlayer.VisibilityMode.STAFF;
            case STAFF -> HubPlayer.VisibilityMode.NONE;
            case NONE -> HubPlayer.VisibilityMode.ALL;
        };
        hubPlayer.setVisibilityMode(next);
        applyVisibility(player);
        return next;
    }

    public void setVisibility(Player player, HubPlayer.VisibilityMode mode) {
        HubPlayer hubPlayer = playerDataService.getOrCreate(player);
        hubPlayer.setVisibilityMode(mode);
        applyVisibility(player);
    }

    public void applyVisibility(Player viewer) {
        if (!isEnabled()) {
            return;
        }
        HubPlayer hubPlayer = playerDataService.getOrCreate(viewer);
        HubPlayer.VisibilityMode mode = hubPlayer.getVisibilityMode();

        for (Player target : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(target)) {
                continue;
            }
            updatePair(viewer, target, mode);
        }
    }

    public void applyToAll(Player joinedPlayer) {
        if (!isEnabled()) {
            return;
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(joinedPlayer)) {
                continue;
            }
            HubPlayer hubViewer = playerDataService.getOrCreate(viewer);
            updatePair(viewer, joinedPlayer, hubViewer.getVisibilityMode());
        }
    }

    private void updatePair(Player viewer, Player target, HubPlayer.VisibilityMode mode) {
        boolean visible = switch (mode) {
            case ALL -> true;
            case STAFF -> configManager.hasPermission(target, "visibility-staff", Permissions.VISIBILITY_STAFF);
            case NONE -> false;
        };
        if (visible) {
            viewer.showPlayer(plugin, target);
        } else {
            viewer.hidePlayer(plugin, target);
        }
        updatePetVisibility(viewer, target, visible);
    }

    private void updatePetVisibility(Player viewer, Player owner, boolean visible) {
        if (cosmeticsManager == null) {
            return;
        }
        Entity pet = cosmeticsManager.getPetEntity(owner.getUniqueId());
        if (pet == null) {
            return;
        }
        if (visible) {
            viewer.showEntity(plugin, pet);
        } else {
            viewer.hideEntity(plugin, pet);
        }
    }
}
