package dev.eychro.solarHub.gui;

import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.util.ItemBuilder;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public abstract class Menu implements InventoryHolder {

    protected final Player player;
    protected final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> clickActions = new HashMap<>();

    protected Menu(Player player, String title, int size) {
        this.player = player;
        this.inventory = Bukkit.createInventory(this, normalizeSize(size), TextUtil.format(player, title));
    }

    public abstract void build();

    public void open() {
        refresh();
        player.openInventory(inventory);
    }

    public void refresh() {
        inventory.clear();
        clickActions.clear();
        build();
    }

    public void setItem(int slot, ItemStack item) {
        setItem(slot, item, null);
    }

    public void setItem(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        if (slot < 0 || slot >= inventory.getSize()) {
            return;
        }
        inventory.setItem(slot, item);
        if (action != null) {
            clickActions.put(slot, action);
        } else {
            clickActions.remove(slot);
        }
    }

    public void fillEmpty(ItemStack filler) {
        if (filler == null) {
            return;
        }
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        ClickType click = event.getClick();
        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP
                || click == ClickType.SWAP_OFFHAND || click == ClickType.NUMBER_KEY
                || click == ClickType.MIDDLE || click == ClickType.DOUBLE_CLICK) {
            return;
        }
        Consumer<InventoryClickEvent> action = clickActions.get(event.getSlot());
        if (action != null) {
            action.accept(event);
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    private int normalizeSize(int size) {
        int clamped = Math.max(9, Math.min(54, size));
        return ((clamped + 8) / 9) * 9;
    }

    protected void populateServerMenu(ConfigurationSection menuSection, HubManager hubManager) {
        if (menuSection == null) {
            return;
        }
        ConfigurationSection itemsSection = menuSection.getConfigurationSection("items");
        ConfigurationSection currentLobbySec = menuSection.getConfigurationSection("current-lobby");
        ConfigurationSection otherLobbySec = menuSection.getConfigurationSection("other-lobby");
        String proxyServer = hubManager.getProxyService().getCurrentServerName();
        String currentServerId = (proxyServer != null && !proxyServer.isEmpty())
                ? proxyServer
                : hubManager.getConfigManager().getServerId();

        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemSec = itemsSection.getConfigurationSection(key);
                if (itemSec == null) {
                    continue;
                }
                int slot = itemSec.getInt("slot", 0);
                String server = itemSec.getString("server", "");
                if (server == null) {
                    server = "";
                }
                boolean isCurrentLobby = !server.isEmpty()
                        && currentServerId != null
                        && server.equalsIgnoreCase(currentServerId);

                String matName = itemSec.getString("material", "STONE");
                if (isCurrentLobby) {
                    String itemCurrentMat = itemSec.getString("current-material");
                    if (itemCurrentMat != null && !itemCurrentMat.isEmpty()) {
                        matName = itemCurrentMat;
                    } else if (currentLobbySec != null) {
                        String globalCurrentMat = currentLobbySec.getString("material");
                        if (globalCurrentMat != null && !globalCurrentMat.isEmpty()) {
                            matName = globalCurrentMat;
                        }
                    }
                }
                Material material = matName != null ? Material.matchMaterial(matName) : Material.STONE;

                int serverOnline = server.isEmpty() ? 0 : hubManager.getProxyService().getPlayerCount(server);
                if (isCurrentLobby && serverOnline == 0) {
                    serverOnline = Bukkit.getOnlinePlayers().size();
                }
                if (!server.isEmpty()) {
                    hubManager.getProxyService().requestPlayerCount(server);
                }

                String menuKey = menuSection.getName();
                MessagesManager messages = hubManager.getMessagesManager();
                String defaultStatus = isCurrentLobby
                        ? (currentLobbySec != null ? currentLobbySec.getString("status-text", "&a✔ Estás en este lobby") : "&a✔ Estás en este lobby")
                        : (otherLobbySec != null ? otherLobbySec.getString("status-text", "&#FCB75C▶ Clic para conectar") : "&#FCB75C▶ Clic para conectar");
                String statusText = isCurrentLobby
                        ? messages.getRaw(player, "menus." + menuKey + ".current-status", defaultStatus)
                        : messages.getRaw(player, "menus." + menuKey + ".connect-status", defaultStatus);

                String defaultName = itemSec.getString("name", key);
                String rawName = messages.getRaw(player, "menus." + menuKey + ".items." + key + ".name", defaultName);
                final int onlineCount = serverOnline;
                String name = (rawName != null ? rawName : key)
                        .replace("%server_online%", String.valueOf(onlineCount))
                        .replace("%lobby_status%", statusText != null ? statusText : "");

                java.util.List<String> configLore = (isCurrentLobby && itemSec.isList("current-lore"))
                        ? itemSec.getStringList("current-lore")
                        : itemSec.getStringList("lore");
                String loreMsgKey = isCurrentLobby
                        ? "menus." + menuKey + ".items." + key + ".current-lore"
                        : "menus." + menuKey + ".items." + key + ".lore";
                java.util.List<String> rawLore = messages.getRawList(player, loreMsgKey, configLore);
                final String finalStatus = statusText != null ? statusText : "";
                java.util.List<String> lore = rawLore.stream()
                        .map(line -> line
                                .replace("%server_online%", String.valueOf(onlineCount))
                                .replace("%lobby_status%", finalStatus))
                        .toList();

                boolean glow = itemSec.getBoolean("glow", false)
                        || (isCurrentLobby && (currentLobbySec == null || currentLobbySec.getBoolean("glow", true)));
                int customModelData = itemSec.getInt("custom-model-data", 0);
                boolean useQueue = itemSec.getBoolean("use-queue", false);

                ItemStack stack = new ItemBuilder(material)
                        .name(player, name)
                        .lore(player, lore)
                        .glow(glow)
                        .customModelData(customModelData)
                        .hideFlags()
                        .build();

                final String targetServer = server;
                final boolean alreadyHere = isCurrentLobby;
                setItem(slot, stack, event -> {
                    if (alreadyHere) {
                        SoundUtil.play(player, Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
                        String raw = messages.getRaw(player, "lobby-already-connected", "%prefix%&eYa estás conectado en &#FCB75C%server%&e.")
                                .replace("%prefix%", messages.getPrefix(player))
                                .replace("%server%", targetServer);
                        player.sendMessage(TextUtil.format(player, raw));
                        return;
                    }
                    player.closeInventory();
                    if (!targetServer.isEmpty()) {
                        SoundUtil.play(player, Sound.ENTITY_ENDERMAN_TELEPORT, 0.7f, 1.2f);
                        if (useQueue && hubManager.getQueueManager().isEnabled()) {
                            if (hubManager.getQueueManager().joinQueue(player, targetServer)) {
                                int pos = hubManager.getQueueManager().getPosition(player, targetServer);
                                String raw = messages.getRaw(player, "queue-joined", "%prefix%&aEntraste a la cola de &#FCB75C%server% &7(Posición: &f#%pos%&7).")
                                        .replace("%prefix%", messages.getPrefix(player))
                                        .replace("%server%", targetServer)
                                        .replace("%pos%", String.valueOf(pos));
                                player.sendMessage(TextUtil.format(player, raw));
                            } else {
                                String raw = messages.getRaw(player, "queue-already", "%prefix%&eYa estás en la cola de &#FCB75C%server%&e.")
                                        .replace("%prefix%", messages.getPrefix(player))
                                        .replace("%server%", targetServer);
                                player.sendMessage(TextUtil.format(player, raw));
                            }
                            return;
                        }
                        String raw = messages.getRaw(player, "server-connecting", "%prefix%&7Conectando a &#FCB75C%server%&7...")
                                .replace("%prefix%", messages.getPrefix(player))
                                .replace("%server%", targetServer);
                        player.sendMessage(TextUtil.format(player, raw));
                        hubManager.getProxyService().connect(player, targetServer);
                    }
                });
            }
        }

        ConfigurationSection fillerSec = menuSection.getConfigurationSection("filler");
        if (fillerSec != null && fillerSec.getBoolean("enabled", true)) {
            String fillerMatName = fillerSec.getString("material", "GRAY_STAINED_GLASS_PANE");
            Material fillerMat = fillerMatName != null ? Material.matchMaterial(fillerMatName) : Material.GRAY_STAINED_GLASS_PANE;
            String fillerName = fillerSec.getString("name", " ");
            fillEmpty(new ItemBuilder(fillerMat).name(player, fillerName).hideFlags().build());
        }
    }
}
