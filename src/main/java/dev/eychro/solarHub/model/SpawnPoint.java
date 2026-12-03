package dev.eychro.solarHub.model;

import org.bukkit.Location;

public class SpawnPoint {

    private final String id;
    private final Location location;
    private final String permission;

    public SpawnPoint(String id, Location location, String permission) {
        this.id = id;
        this.location = location;
        this.permission = permission;
    }

    public String getId() {
        return id;
    }

    public Location getLocation() {
        return location != null ? location.clone() : null;
    }

    public String getPermission() {
        return permission;
    }
}
