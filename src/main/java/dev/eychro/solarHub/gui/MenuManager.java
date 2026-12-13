package dev.eychro.solarHub.gui;

import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.gui.menus.CosmeticsMenu;
import dev.eychro.solarHub.gui.menus.HatsMenu;
import dev.eychro.solarHub.gui.menus.LobbySelectorMenu;
import dev.eychro.solarHub.gui.menus.ParticlesMenu;
import dev.eychro.solarHub.gui.menus.PetsMenu;
import dev.eychro.solarHub.gui.menus.ServerSelectorMenu;
import dev.eychro.solarHub.gui.menus.SettingsMenu;
import dev.eychro.solarHub.gui.menus.SuitsMenu;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Locale;

public class MenuManager {

    private final HubManager hubManager;

    public MenuManager(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    public void closeAllMenus() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu) {
                player.closeInventory();
            }
        }
    }

    public void openServerSelector(Player player) {
        new ServerSelectorMenu(player, hubManager).open();
    }

    public void openLobbySelector(Player player) {
        new LobbySelectorMenu(player, hubManager).open();
    }

    public void openSettings(Player player) {
        new SettingsMenu(player, hubManager).open();
    }

    public void openCosmetics(Player player) {
        if (!hubManager.getCosmeticsManager().isEnabled()) {
            player.sendMessage(hubManager.getMessagesManager().get(player, "module-disabled", "%prefix%&cEste módulo está desactivado actualmente."));
            return;
        }
        new CosmeticsMenu(player, hubManager).open();
    }

    public void openParticles(Player player) {
        if (!hubManager.getCosmeticsManager().isEnabled()) {
            player.sendMessage(hubManager.getMessagesManager().get(player, "module-disabled", "%prefix%&cEste módulo está desactivado actualmente."));
            return;
        }
        new ParticlesMenu(player, hubManager).open();
    }

    public void openHats(Player player) {
        if (!hubManager.getCosmeticsManager().isEnabled()) {
            player.sendMessage(hubManager.getMessagesManager().get(player, "module-disabled", "%prefix%&cEste módulo está desactivado actualmente."));
            return;
        }
        new HatsMenu(player, hubManager).open();
    }

    public void openPets(Player player) {
        if (!hubManager.getCosmeticsManager().isEnabled()) {
            player.sendMessage(hubManager.getMessagesManager().get(player, "module-disabled", "%prefix%&cEste módulo está desactivado actualmente."));
            return;
        }
        new PetsMenu(player, hubManager).open();
    }

    public void openSuits(Player player) {
        if (!hubManager.getCosmeticsManager().isEnabled()) {
            player.sendMessage(hubManager.getMessagesManager().get(player, "module-disabled", "%prefix%&cEste módulo está desactivado actualmente."));
            return;
        }
        new SuitsMenu(player, hubManager).open();
    }

    public boolean openMenuById(Player player, String id) {
        if (id == null || id.isEmpty()) {
            return false;
        }
        String key = id.toLowerCase(Locale.ROOT);
        switch (key) {
            case "server-selector" -> openServerSelector(player);
            case "lobby-selector" -> openLobbySelector(player);
            case "settings", "profile" -> openSettings(player);
            case "cosmetics" -> openCosmetics(player);
            case "particles" -> openParticles(player);
            case "hats" -> openHats(player);
            case "pets" -> openPets(player);
            case "suits" -> openSuits(player);
            default -> {
                ConfigurationSection customSection = hubManager.getMenusConfig().getMenusConfig().getConfigurationSection(id);
                if (customSection == null) {
                    return false;
                }
                String title = customSection.getString("title", "&#FCB75CS&#FDC377o&#FDCF92l&#FEDBAEa&#FEE7C9r&#FFF3E4H&#FFFFFFub");
                int size = customSection.getInt("size", 27);
                new Menu(player, title, size) {
                    @Override
                    public void build() {
                        populateServerMenu(customSection, hubManager);
                    }
                }.open();
            }
        }
        return true;
    }
}
