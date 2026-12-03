package dev.eychro.solarHub.module.hotbar;

import org.bukkit.Material;

import java.util.List;

public class HotbarItem {

    private final String id;
    private final boolean enabled;
    private final int slot;
    private final Material material;
    private final String name;
    private final List<String> lore;
    private final String action;

    public HotbarItem(String id, boolean enabled, int slot, Material material, String name, List<String> lore, String action) {
        this.id = id;
        this.enabled = enabled;
        this.slot = slot;
        this.material = material;
        this.name = name;
        this.lore = lore;
        this.action = action;
    }

    public String getId() {
        return id;
    }

    public boolean isEnabled() {
        return enabled;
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

    public String getAction() {
        return action;
    }
}
