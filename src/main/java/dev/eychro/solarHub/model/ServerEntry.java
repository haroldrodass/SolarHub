package dev.eychro.solarHub.model;

import org.bukkit.Material;

import java.util.List;

public class ServerEntry {

    private final String id;
    private final int slot;
    private final Material material;
    private final String name;
    private final List<String> lore;
    private final String server;

    public ServerEntry(String id, int slot, Material material, String name, List<String> lore, String server) {
        this.id = id;
        this.slot = slot;
        this.material = material;
        this.name = name;
        this.lore = lore;
        this.server = server;
    }

    public String getId() {
        return id;
    }

    public int getSlot() {
        return slot;
    }

    public Material getMaterial() {
        return material;
    }

    public String getName() {
        return name;
    }

    public List<String> getLore() {
        return lore;
    }

    public String getServer() {
        return server;
    }
}
