package dev.eychro.solarHub.module.queue;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.service.ProxyService;
import dev.eychro.solarHub.util.TaskUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class QueueManager implements Module {

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final MessagesManager messagesManager;
    private final ProxyService proxyService;
    private final Map<String, Queue<UUID>> queues = new ConcurrentHashMap<>();

    private BukkitTask processTask;
    private BukkitTask actionBarTask;

    public QueueManager(SolarHub plugin, ConfigManager configManager, MessagesManager messagesManager, ProxyService proxyService) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.messagesManager = messagesManager;
        this.proxyService = proxyService;
    }

    @Override
    public String getName() {
        return "Queue";
    }

    @Override
    public void enable() {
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
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("queue");
    }

    public boolean joinQueue(Player player, String server) {
        if (!isEnabled() || server == null || server.isEmpty()) {
            return false;
        }
        String key = server.toLowerCase(Locale.ROOT);
        Queue<UUID> existing = queues.get(key);
        if (existing != null && existing.contains(player.getUniqueId())) {
            return false;
        }
        leaveAll(player);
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
                queues.remove(entry.getKey(), queue);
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
                return entry.getKey();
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
            String server = entry.getKey();
            Queue<UUID> queue = entry.getValue();
            int total = queue.size();
            int pos = 1;
            for (UUID uuid : queue) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.isOnline()) {
                    String raw = messagesManager.getRaw(player, "queue-actionbar",
                                    "&7Cola de &#FCB75C%server% &8| &7Posición: &f#%pos%&7/&f%total%")
                            .replace("%server%", server)
                            .replace("%pos%", String.valueOf(pos))
                            .replace("%total%", String.valueOf(total));
                    player.sendActionBar(TextUtil.format(player, raw));
                }
                pos++;
            }
        }
    }

    private void processQueues() {
        for (Map.Entry<String, Queue<UUID>> entry : queues.entrySet()) {
            String server = entry.getKey();
            Queue<UUID> queue = entry.getValue();
            UUID next = queue.poll();
            while (next != null) {
                Player player = Bukkit.getPlayer(next);
                if (player != null && player.isOnline()) {
                    proxyService.connect(player, server);
                    break;
                }
                next = queue.poll();
            }
            if (queue.isEmpty()) {
                queues.remove(server, queue);
            }
        }
    }
}
