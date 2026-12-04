package dev.eychro.solarHub.service;

import dev.eychro.solarHub.SolarHub;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class ProxyService implements PluginMessageListener {

    private static final String CHANNEL = "BungeeCord";
    private static final int MAX_TRACKED_SERVERS = 128;
    private static final int MAX_SERVER_NAME_LENGTH = 64;

    private final SolarHub plugin;
    private final Map<String, Integer> serverCounts = new ConcurrentHashMap<>();
    private volatile String currentServerName;

    public ProxyService(SolarHub plugin) {
        this.plugin = plugin;
        Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        Bukkit.getMessenger().registerIncomingPluginChannel(plugin, CHANNEL, this);
    }

    public void connect(Player player, String serverName) {
        if (player == null || serverName == null || serverName.isEmpty()) {
            return;
        }
        sendMessage(player, "Connect", serverName);
    }

    public void requestPlayerCount(String serverName) {
        if (serverName == null || serverName.isEmpty()) {
            return;
        }
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        if (online.isEmpty()) {
            return;
        }
        Player carrier = online.iterator().next();
        sendMessage(carrier, "PlayerCount", serverName);
    }

    public void requestNetworkCount() {
        requestPlayerCount("ALL");
        if (currentServerName == null) {
            requestCurrentServer();
        }
    }

    public void requestCurrentServer() {
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        if (online.isEmpty()) {
            return;
        }
        Player carrier = online.iterator().next();
        if (!carrier.isOnline()) {
            return;
        }
        try (ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
             DataOutputStream out = new DataOutputStream(byteOut)) {
            out.writeUTF("GetServer");
            carrier.sendPluginMessage(plugin, CHANNEL, byteOut.toByteArray());
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Error solicitando GetServer al proxy", e);
        }
    }

    public String getCurrentServerName() {
        return currentServerName;
    }

    public int getPlayerCount(String serverName) {
        if (serverName == null) {
            return 0;
        }
        return serverCounts.getOrDefault(serverName.toLowerCase(Locale.ROOT), 0);
    }

    public int getNetworkOnline() {
        return serverCounts.getOrDefault("all", Bukkit.getOnlinePlayers().size());
    }

    private void sendMessage(Player player, String subChannel, String argument) {
        if (!player.isOnline()) {
            return;
        }
        try (ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
             DataOutputStream out = new DataOutputStream(byteOut)) {
            out.writeUTF(subChannel);
            out.writeUTF(argument);
            player.sendPluginMessage(plugin, CHANNEL, byteOut.toByteArray());
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Error enviando mensaje de proxy (" + subChannel + ")", e);
        }
    }

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, byte @NotNull [] message) {
        if (!CHANNEL.equals(channel) || message.length == 0 || message.length > 512) {
            return;
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
            String subChannel = in.readUTF();
            if ("GetServer".equals(subChannel)) {
                String serverName = in.readUTF();
                if (!serverName.isEmpty() && serverName.length() <= MAX_SERVER_NAME_LENGTH) {
                    this.currentServerName = serverName;
                }
            } else if ("PlayerCount".equals(subChannel)) {
                String server = in.readUTF();
                int count = in.readInt();
                if (count < 0 || server.isEmpty() || server.length() > MAX_SERVER_NAME_LENGTH) {
                    return;
                }
                String key = server.toLowerCase(Locale.ROOT);
                if (serverCounts.containsKey(key) || serverCounts.size() < MAX_TRACKED_SERVERS) {
                    serverCounts.put(key, count);
                }
            }
        } catch (IOException ignored) {
        }
    }

    public void shutdown() {
        Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin, CHANNEL);
        Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, CHANNEL, this);
        serverCounts.clear();
    }
}
