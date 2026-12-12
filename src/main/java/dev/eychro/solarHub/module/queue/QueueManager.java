package dev.eychro.solarHub.module.queue;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MenusConfig;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.service.ProxyService;
import dev.eychro.solarHub.util.TaskUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class QueueManager implements Module {

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final MenusConfig menusConfig;
    private final MessagesManager messagesManager;
    private final ProxyService proxyService;
    private final Map<String, Queue<UUID>> queues = new ConcurrentHashMap<>();
    private final Map<String, String> canonicalNames = new ConcurrentHashMap<>();
    private volatile Map<String, String> allowedServers = Map.of();

    private BukkitTask processTask;
    private BukkitTask actionBarTask;

    public QueueManager(SolarHub plugin, ConfigManager configManager, MenusConfig menusConfig,
                        MessagesManager messagesManager, ProxyService proxyService) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.menusConfig = menusConfig;
        this.messagesManager = messagesManager;
        this.proxyService = proxyService;
    }

    @Override
    public String getName() {
        return "Queue";
    }

    @Override
    public void enable() {
        reloadAllowedServers();
        if (!isEnabled()) {
            return;
        }
        long intervalTicks = Math.max(10L, configManager.getConfig().getLong("queue.interval-ticks", 40L));
        processTask = TaskUtil.runTimer(plugin, this::processQueues, intervalTicks, intervalTicks);
        actionBarTask = TaskUtil.runTimer(plugin, this::sendQueueActionBars, 20L, 20L);
    }

    @Override
    public void disable() {
        if (processTask != null) {
            processTask.cancel();
            processTask = null;
        }
        if (actionBarTask != null) {
            actionBarTask.cancel();
            actionBarTask = null;
        }
        queues.clear();
        canonicalNames.clear();
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("queue");
    }

    private void reloadAllowedServers() {
        Map<String, String> resolved = new LinkedHashMap<>();

        List<String> configured = configManager.getConfig().getStringList("queue.allowed-servers");
        for (String srv : configured) {
            registerAllowed(resolved, srv);
        }

        if (resolved.isEmpty() && menusConfig != null) {
            FileConfiguration menus = menusConfig.getMenusConfig();
            if (menus != null) {
                for (String menuKey : menus.getKeys(false)) {
                    ConfigurationSection itemsSec = menus.getConfigurationSection(menuKey + ".items");
                    if (itemsSec == null) {
                        continue;
                    }
                    for (String itemKey : itemsSec.getKeys(false)) {
                        registerAllowed(resolved, itemsSec.getString(itemKey + ".server"));
                    }
                }
            }
            FileConfiguration hotbar = menusConfig.getHotbarConfig();
            if (hotbar != null) {
                ConfigurationSection itemsSec = hotbar.getConfigurationSection("items");
                if (itemsSec != null) {
                    for (String itemKey : itemsSec.getKeys(false)) {
                        String action = itemsSec.getString(itemKey + ".action", "");
                        if (action != null && action.regionMatches(true, 0, "SERVER:", 0, "SERVER:".length())) {
                            registerAllowed(resolved, action.substring("SERVER:".length()).trim());
                        }
                    }
                }
            }
        }

        this.allowedServers = Collections.unmodifiableMap(resolved);
    }

    private void registerAllowed(Map<String, String> map, String serverName) {
        if (serverName == null) {
            return;
        }
        String trimmed = serverName.trim();
        if (trimmed.isEmpty() || trimmed.length() > 64) {
            return;
        }
        map.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
    }

    public String resolveAllowedServer(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        return allowedServers.get(input.trim().toLowerCase(Locale.ROOT));
    }

    public Collection<String> getAllowedServers() {
        return allowedServers.values();
    }

    public boolean joinQueue(Player player, String server) {
        if (!isEnabled() || server == null || server.isBlank()) {
            return false;
        }
        String trimmed = server.trim();
        String key = trimmed.toLowerCase(Locale.ROOT);
        String canonical = allowedServers.getOrDefault(key, trimmed);
        Queue<UUID> existing = queues.get(key);
        if (existing != null && existing.contains(player.getUniqueId())) {
            return false;
        }
        leaveAll(player);
        canonicalNames.put(key, canonical);
        Queue<UUID> queue = queues.computeIfAbsent(key, k -> new ConcurrentLinkedQueue<>());
        queue.add(player.getUniqueId());
        return true;
    }

    public boolean leaveAll(Player player) {
        boolean removed = false;
        for (Map.Entry<String, Queue<UUID>> entry : queues.entrySet()) {
            Queue<UUID> queue = entry.getValue();
            if (queue.remove(player.getUniqueId())) {
                removed = true;
            }
            if (queue.isEmpty()) {
                if (queues.remove(entry.getKey(), queue)) {
                    canonicalNames.remove(entry.getKey());
                }
            }
        }
        return removed;
    }

    public int getPosition(Player player, String server) {
        if (server == null || server.isEmpty()) {
            return -1;
        }
        Queue<UUID> queue = queues.get(server.toLowerCase(Locale.ROOT));
        if (queue == null) {
            return -1;
        }
        int pos = 1;
        for (UUID uuid : queue) {
            if (uuid.equals(player.getUniqueId())) {
                return pos;
            }
            pos++;
        }
        return -1;
    }

    public String getQueuedServer(Player player) {
        if (player == null) {
            return null;
        }
        UUID uuid = player.getUniqueId();
        for (Map.Entry<String, Queue<UUID>> entry : queues.entrySet()) {
            if (entry.getValue().contains(uuid)) {
                return canonicalNames.getOrDefault(entry.getKey(), entry.getKey());
            }
        }
        return null;
    }

    public int getPosition(Player player) {
        String server = getQueuedServer(player);
        return server != null ? getPosition(player, server) : -1;
    }

    private void sendQueueActionBars() {
        for (Map.Entry<String, Queue<UUID>> entry : queues.entrySet()) {
            String key = entry.getKey();
            String displayServer = canonicalNames.getOrDefault(key, key);
            Queue<UUID> queue = entry.getValue();
            int total = queue.size();
            int pos = 1;
            for (UUID uuid : queue) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.isOnline()) {
                    String raw = messagesManager.getRaw(player, "queue-actionbar",
                                    "&7Cola de &#FCB75C%server% &8| &7Posición: &f#%pos%&7/&f%total%")
                            .replace("%pos%", String.valueOf(pos))
                            .replace("%total%", String.valueOf(total));
                    player.sendActionBar(TextUtil.formatWithLiteral(player, raw, "%server%", displayServer));
                }
                pos++;
            }
        }
    }

    private void processQueues() {
        for (Map.Entry<String, Queue<UUID>> entry : queues.entrySet()) {
            String key = entry.getKey();
            String targetServer = canonicalNames.getOrDefault(key, key);
            Queue<UUID> queue = entry.getValue();
            UUID next = queue.poll();
            while (next != null) {
                Player player = Bukkit.getPlayer(next);
                if (player != null && player.isOnline()) {
                    proxyService.connect(player, targetServer);
                    break;
                }
                next = queue.poll();
            }
            if (queue.isEmpty()) {
                if (queues.remove(key, queue)) {
                    canonicalNames.remove(key);
                }
            }
        }
    }
}
