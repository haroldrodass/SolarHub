package dev.eychro.solarHub.service;

import dev.eychro.solarHub.model.HubPlayer;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerDataService {

    private final StorageService storageService;
    private final Map<UUID, HubPlayer> players = new ConcurrentHashMap<>();

    public PlayerDataService(StorageService storageService) {
        this.storageService = storageService;
    }

    public HubPlayer preload(UUID uuid) {
        HubPlayer loaded = storageService.loadPlayer(uuid);
        players.put(uuid, loaded);
        return loaded;
    }

    public HubPlayer getOrCreate(Player player) {
        return players.computeIfAbsent(player.getUniqueId(), storageService::loadPlayer);
    }

    public HubPlayer get(UUID uuid) {
        return players.get(uuid);
    }

    public void save(HubPlayer hubPlayer) {
        if (hubPlayer != null) {
            storageService.savePlayerAsync(hubPlayer);
        }
    }

    public void saveAndRemove(UUID uuid) {
        HubPlayer hubPlayer = players.remove(uuid);
        if (hubPlayer != null) {
            storageService.savePlayerAsync(hubPlayer);
        }
    }

    public void saveAllSync() {
        for (HubPlayer hubPlayer : players.values()) {
            storageService.savePlayerSync(hubPlayer);
        }
    }

    public void remove(UUID uuid) {
        players.remove(uuid);
    }

    public void clear() {
        saveAllSync();
        players.clear();
    }
}
