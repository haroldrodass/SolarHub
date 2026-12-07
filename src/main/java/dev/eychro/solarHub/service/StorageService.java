package dev.eychro.solarHub.service;

import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.parkour.ParkourManager;

import java.util.Map;
import java.util.UUID;

public interface StorageService {

    void initialize();

    void shutdown();

    HubPlayer loadPlayer(UUID uuid);

    void savePlayerAsync(HubPlayer hubPlayer);

    void savePlayerSync(HubPlayer hubPlayer);

    void saveString(UUID uuid, String key, String value);

    String loadString(UUID uuid, String key);

    default boolean supportsSharedParkourRecords() {
        return false;
    }

    default Map<UUID, ParkourManager.ParkourRecord> loadParkourRecords() {
        return Map.of();
    }

    default void saveParkourRecordAsync(ParkourManager.ParkourRecord record) {
    }
}
