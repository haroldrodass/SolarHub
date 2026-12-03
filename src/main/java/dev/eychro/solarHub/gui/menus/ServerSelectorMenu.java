package dev.eychro.solarHub.gui.menus;

import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.gui.Menu;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class ServerSelectorMenu extends Menu {

    private final HubManager hubManager;

    public ServerSelectorMenu(Player player, HubManager hubManager) {
        super(
                player,
                hubManager.getMenusConfig().getMenusConfig().getString(
                        "server-selector.title",
                        "&#FCB75C&lS&#FDC377&lo&#FDCF92&ll&#FEDBAE&la&#FEE7C9&lr&#FFF3E4&lH&#FFFFFF&lub &8| &7Modalidades"
                ),
                hubManager.getMenusConfig().getMenusConfig().getInt("server-selector.size", 27)
        );
        this.hubManager = hubManager;
    }

    @Override
    public void build() {
        ConfigurationSection section = hubManager.getMenusConfig().getMenusConfig().getConfigurationSection("server-selector");
        populateServerMenu(section, hubManager);
    }
}
