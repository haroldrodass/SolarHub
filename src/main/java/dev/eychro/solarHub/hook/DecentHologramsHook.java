package dev.eychro.solarHub.hook;

import eu.decentsoftware.holograms.api.DHAPI;
import eu.decentsoftware.holograms.api.holograms.Hologram;
import org.bukkit.Location;

import java.util.List;

public class DecentHologramsHook {

    public boolean createHologram(String name, Location location, List<String> lines) {
        if (name == null || name.isEmpty() || location == null || location.getWorld() == null) {
            return false;
        }
        if (DHAPI.getHologram(name) != null) {
            DHAPI.removeHologram(name);
        }
        Hologram hologram = DHAPI.createHologram(name, location, true, lines);
        return hologram != null;
    }

    public boolean removeHologram(String name) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        Hologram hologram = DHAPI.getHologram(name);
        if (hologram == null) {
            return false;
        }
        DHAPI.removeHologram(name);
        return true;
    }

    public boolean exists(String name) {
        return name != null && !name.isEmpty() && DHAPI.getHologram(name) != null;
    }
}
