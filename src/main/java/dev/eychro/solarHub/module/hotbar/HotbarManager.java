package dev.eychro.solarHub.module.hotbar;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MenusConfig;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.service.PlayerDataService;
import dev.eychro.solarHub.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HotbarManager implements Module {

    private final ConfigManager configManager;
    private final MenusConfig menusConfig;
    private final MessagesManager messagesManager;
    private final PlayerDataService playerDataService;
    private final NamespacedKey hotbarItemKey;
    private final Map<Integer, HotbarItem> itemsBySlot = new LinkedHashMap<>();
    private final Map<String, HotbarItem> itemsById = new LinkedHashMap<>();

    public HotbarManager(SolarHub plugin, ConfigManager configManager, MenusConfig menusConfig,
                         MessagesManager messagesManager, PlayerDataService playerDataService) {
        this.configManager = configManager;
        this.menusConfig = menusConfig;
        this.messagesManager = messagesManager;
        this.playerDataService = playerDataService;
        this.hotbarItemKey = new NamespacedKey(plugin, "hotbar_item");
    }

    @Override
    public String getName() {
        return "Hotbar";
    }

    @Override
    public void enable() {
        itemsBySlot.clear();
        itemsById.clear();
        if (!isEnabled()) {
            return;
        }

        FileConfiguration hotbarConfig = menusConfig.getHotbarConfig();
        ConfigurationSection itemsSection = hotbarConfig.getConfigurationSection("items");
        if (itemsSection == null) {
            return;
        }

        for (String key : itemsSection.getKeys(false)) {
            ConfigurationSection section = itemsSection.getConfigurationSection(key);
            if (section == null || !section.getBoolean("enabled", true)) {
                continue;
            }

            int slot = section.getInt("slot", 0);
            if (slot < 0 || slot > 8) {
                continue;
            }

            Material material = Material.matchMaterial(section.getString("material", "STONE"));
            if (material == null) {
                material = Material.STONE;
            }

            String name = section.getString("name", key);
            List<String> lore = section.getStringList("lore");
            String action = section.getString("action", "");

            HotbarItem hotbarItem = new HotbarItem(key, true, slot, material, name, lore, action);
            itemsBySlot.put(slot, hotbarItem);
            itemsById.put(key.toLowerCase(Locale.ROOT), hotbarItem);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            HubPlayer hubPlayer = playerDataService.get(player.getUniqueId());
            if (hubPlayer == null || !hubPlayer.isBuildMode()) {
                giveItems(player);
            }
        }
    }

    @Override
    public void disable() {
        itemsBySlot.clear();
        itemsById.clear();
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("hotbar");
    }

    public void giveItems(Player player) {
        if (!isEnabled() || player == null) {
            return;
        }
        HubPlayer hubPlayer = playerDataService.getOrCreate(player);
        for (HotbarItem item : itemsBySlot.values()) {
            if ("VISIBILITY_TOGGLE".equalsIgnoreCase(item.getAction())) {
                player.getInventory().setItem(item.getSlot(), buildVisibilityStack(player, item, hubPlayer.getVisibilityMode()));
                continue;
            }
            String localizedName = messagesManager.getRaw(player, "hotbar." + item.getId() + ".name", item.getName());
            List<String> localizedLore = messagesManager.getRawList(player, "hotbar." + item.getId() + ".lore", item.getLore());
            ItemBuilder builder = new ItemBuilder(item.getMaterial())
                    .name(player, localizedName)
                    .lore(player, localizedLore)
                    .hideFlags();
            if (item.getMaterial() == Material.PLAYER_HEAD) {
                builder.skullOwner(player);
            }
            ItemStack stack = builder.build();
            tagHotbarItem(stack, item.getId());
            player.getInventory().setItem(item.getSlot(), stack);
        }
    }

    public void updateVisibilityItem(Player player, HubPlayer.VisibilityMode mode) {
        if (!isEnabled() || player == null) {
            return;
        }
        for (HotbarItem item : itemsBySlot.values()) {
            if ("VISIBILITY_TOGGLE".equalsIgnoreCase(item.getAction())) {
                player.getInventory().setItem(item.getSlot(), buildVisibilityStack(player, item, mode));
            }
        }
    }

    private ItemStack buildVisibilityStack(Player player, HotbarItem item, HubPlayer.VisibilityMode mode) {
        Material material = item.getMaterial();
        String name = item.getName();
        List<String> lore = item.getLore();

        ConfigurationSection stateSection = menusConfig.getHotbarConfig()
                .getConfigurationSection("items." + item.getId() + ".states." + mode.name());
        if (stateSection != null) {
            String matName = stateSection.getString("material", "");
            Material stateMat = matName != null ? Material.matchMaterial(matName) : null;
            if (stateMat != null) {
                material = stateMat;
            }
            name = stateSection.getString("name", name);
            if (stateSection.isList("lore")) {
                lore = stateSection.getStringList("lore");
            }
        }

        String stateKey = mode.name().toLowerCase(Locale.ROOT);
        String localizedName = messagesManager.getRaw(player, "hotbar." + item.getId() + ".states." + stateKey + ".name", name);
        List<String> localizedLore = messagesManager.getRawList(player, "hotbar." + item.getId() + ".lore", lore);

        ItemBuilder builder = new ItemBuilder(material)
                .name(player, localizedName)
                .lore(player, localizedLore)
                .hideFlags();
        if (material == Material.PLAYER_HEAD) {
            builder.skullOwner(player);
        }
        ItemStack stack = builder.build();
        tagHotbarItem(stack, item.getId());
        return stack;
    }

    private void tagHotbarItem(ItemStack stack, String id) {
        if (stack == null || id == null || id.isEmpty()) {
            return;
        }
        stack.editMeta(meta -> meta.getPersistentDataContainer()
                .set(hotbarItemKey, PersistentDataType.STRING, id.toLowerCase(Locale.ROOT)));
    }

    public HotbarItem getItemFromStack(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return null;
        }
        String id = stack.getPersistentDataContainer().get(hotbarItemKey, PersistentDataType.STRING);
        if (id == null || id.isEmpty()) {
            return null;
        }
        return itemsById.get(id);
    }

    public HotbarItem getItemAtSlot(int slot) {
        return itemsBySlot.get(slot);
    }

    public Map<Integer, HotbarItem> getItemsBySlot() {
        return Collections.unmodifiableMap(itemsBySlot);
    }
}
