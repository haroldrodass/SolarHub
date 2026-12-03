package dev.eychro.solarHub.gui.menus;

import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.gui.Menu;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class LobbySelectorMenu extends Menu {

    private final HubManager hubManager;

    public LobbySelectorMenu(Player player, HubManager hubManager) {
        super(
                player,
                hubManager.getMenusConfig().getMenusConfig().getString(
                        "lobby-selector.title",
                        "&#FCB75C&lS&#FDC377&lo&#FDCF92&ll&#FEDBAE&la&#FEE7C9&lr&#FFF3E4&lH&#FFFFFF&lub &8| &7Lobbies"
                ),
                hubManager.getMenusConfig().getMenusConfig().getInt("lobby-selector.size", 27)
        );
        this.hubManager = hubManager;
    }

    @Override
    public void build() {
        ConfigurationSection section = hubManager.getMenusConfig().getMenusConfig().getConfigurationSection("lobby-selector");
        populateServerMenu(section, hubManager);
    }
}
