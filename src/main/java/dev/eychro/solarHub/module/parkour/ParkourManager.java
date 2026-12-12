package dev.eychro.solarHub.module.parkour;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.service.StorageService;
import dev.eychro.solarHub.util.LocationUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class ParkourManager implements Module {

    public record ParkourRecord(UUID uuid, String playerName, long timeMs) {
    }

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final StorageService storageService;
    private final Map<UUID, Long> startTimes = new ConcurrentHashMap<>();
    private final Map<UUID, Location> playerCheckpoints = new ConcurrentHashMap<>();
    private final Map<UUID, ParkourRecord> bestRecords = new ConcurrentHashMap<>();
    private final Set<UUID> checkpointTeleports = ConcurrentHashMap.newKeySet();
    private final Object fileWriteLock = new Object();

    private File dataFile;
    private FileConfiguration dataConfig;
    private Location startLocation;
    private Location endLocation;
    private final List<Location> courseCheckpoints = new ArrayList<>();
    private BukkitTask recordsSyncTask;

    public ParkourManager(SolarHub plugin, ConfigManager configManager, StorageService storageService) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.storageService = storageService;
    }

    @Override
    public String getName() {
        return "Parkour";
    }

    @Override
    public void enable() {
        startTimes.clear();
        playerCheckpoints.clear();
        courseCheckpoints.clear();
        startLocation = null;
        endLocation = null;

        if (!isEnabled()) {
            return;
        }

        dataFile = new File(plugin.getDataFolder(), "data/parkour.yml");
        if (!dataFile.exists()) {
            dataConfig = new YamlConfiguration();
            return;
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        startLocation = LocationUtil.fromSection(dataConfig.getConfigurationSection("start"));
        endLocation = LocationUtil.fromSection(dataConfig.getConfigurationSection("end"));

        ConfigurationSection cpSec = dataConfig.getConfigurationSection("checkpoints");
        if (cpSec != null) {
            for (String key : cpSec.getKeys(false)) {
                Location loc = LocationUtil.fromSection(cpSec.getConfigurationSection(key));
                if (loc != null) {
                    courseCheckpoints.add(loc);
                }
            }
        }

        bestRecords.clear();
        if (storageService != null && storageService.supportsSharedParkourRecords()) {
            refreshSharedRecordsAsync();
            recordsSyncTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::refreshSharedRecords, 1200L, 1200L);
        } else {
            ConfigurationSection recSec = dataConfig.getConfigurationSection("records");
            if (recSec != null) {
                for (String uuidStr : recSec.getKeys(false)) {
                    try {
                        UUID uuid = UUID.fromString(uuidStr);
                        String name = recSec.getString(uuidStr + ".name", "Unknown");
                        long time = recSec.getLong(uuidStr + ".time", -1L);
                        if (time >= 0L) {
                            bestRecords.put(uuid, new ParkourRecord(uuid, name, time));
                        }
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }
    }

    @Override
    public void disable() {
        if (recordsSyncTask != null) {
            recordsSyncTask.cancel();
            recordsSyncTask = null;
        }
        startTimes.clear();
        playerCheckpoints.clear();
        checkpointTeleports.clear();
        courseCheckpoints.clear();
        startLocation = null;
        endLocation = null;
    }

    private void refreshSharedRecordsAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, this::refreshSharedRecords);
    }

    private void refreshSharedRecords() {
        if (storageService == null || !storageService.supportsSharedParkourRecords()) {
            return;
        }
        Map<UUID, ParkourRecord> loaded = storageService.loadParkourRecords();
        for (Map.Entry<UUID, ParkourRecord> entry : loaded.entrySet()) {
            bestRecords.merge(entry.getKey(), entry.getValue(),
                    (existing, incoming) -> incoming.timeMs() <= existing.timeMs() ? incoming : existing);
        }
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("parkour");
    }

    public void setStartLocation(Location location) {
        this.startLocation = location.getBlock().getLocation();
        ensureConfig();
        LocationUtil.toSection(dataConfig.createSection("start"), startLocation);
        saveFile();
    }

    public void setEndLocation(Location location) {
        this.endLocation = location.getBlock().getLocation();
        ensureConfig();
        LocationUtil.toSection(dataConfig.createSection("end"), endLocation);
        saveFile();
    }

    public void addCheckpointLocation(Location location) {
        Location blockLoc = location.getBlock().getLocation();
        courseCheckpoints.add(blockLoc);
        ensureConfig();
        String key = "cp_" + courseCheckpoints.size();
        LocationUtil.toSection(dataConfig.createSection("checkpoints." + key), blockLoc);
        saveFile();
    }

    public boolean isStartLocation(Location loc) {
        return sameBlock(startLocation, loc);
    }

    public boolean isEndLocation(Location loc) {
        return sameBlock(endLocation, loc);
    }

    public boolean isCheckpointLocation(Location loc) {
        for (Location cp : courseCheckpoints) {
            if (sameBlock(cp, loc)) {
                return true;
            }
        }
        return false;
    }

    public void start(Player player, Location startCheckpoint) {
        if (!isEnabled()) {
            return;
        }
        startTimes.put(player.getUniqueId(), System.currentTimeMillis());
        if (startCheckpoint != null) {
            playerCheckpoints.put(player.getUniqueId(), startCheckpoint.clone());
        }
    }

    public boolean setCheckpoint(Player player, Location location) {
        if (!isEnabled() || !isInParkour(player)) {
            return false;
        }
        Location current = playerCheckpoints.get(player.getUniqueId());
        if (sameBlock(current, location)) {
            return false;
        }
        playerCheckpoints.put(player.getUniqueId(), location.clone());
        return true;
    }

    public long finish(Player player) {
        Long started = startTimes.remove(player.getUniqueId());
        playerCheckpoints.remove(player.getUniqueId());
        if (started == null) {
            return -1L;
        }
        return System.currentTimeMillis() - started;
    }

    public void reset(Player player) {
        UUID uuid = player.getUniqueId();
        startTimes.remove(uuid);
        playerCheckpoints.remove(uuid);
        checkpointTeleports.remove(uuid);
    }

    public boolean isInParkour(Player player) {
        return startTimes.containsKey(player.getUniqueId());
    }

    public boolean isCheckpointTeleporting(UUID uuid) {
        return checkpointTeleports.contains(uuid);
    }

    public boolean teleportToCheckpoint(Player player) {
        Location checkpoint = getCheckpoint(player);
        if (checkpoint == null) {
            return false;
        }
        UUID uuid = player.getUniqueId();
        checkpointTeleports.add(uuid);
        player.setFallDistance(0.0f);
        player.teleportAsync(checkpoint.add(0.5, 0.2, 0.5))
                .whenComplete((ok, err) -> checkpointTeleports.remove(uuid));
        return true;
    }

    public Location getCheckpoint(Player player) {
        Location loc = playerCheckpoints.get(player.getUniqueId());
        return loc != null ? loc.clone() : null;
    }

    public boolean recordTime(Player player, long elapsedMs) {
        if (player == null || elapsedMs < 0L) {
            return false;
        }
        ParkourRecord current = bestRecords.get(player.getUniqueId());
        if (current != null && elapsedMs >= current.timeMs()) {
            return false;
        }
        ParkourRecord updated = new ParkourRecord(player.getUniqueId(), player.getName(), elapsedMs);
        bestRecords.put(player.getUniqueId(), updated);
        if (storageService != null && storageService.supportsSharedParkourRecords()) {
            storageService.saveParkourRecordAsync(updated);
        } else {
            ensureConfig();
            String path = "records." + player.getUniqueId();
            dataConfig.set(path + ".name", player.getName());
            dataConfig.set(path + ".time", elapsedMs);
            saveFile();
        }
        return true;
    }

    public long getBestTime(UUID uuid) {
        ParkourRecord record = bestRecords.get(uuid);
        return record != null ? record.timeMs() : -1L;
    }

    public List<ParkourRecord> getTopRecords(int limit) {
        return bestRecords.values().stream()
                .sorted(Comparator.comparingLong(ParkourRecord::timeMs))
                .limit(Math.max(1, limit))
                .toList();
    }

    public static String formatTime(long elapsedMs) {
        if (elapsedMs < 0L) {
            return "--";
        }
        return String.format(Locale.ROOT, "%.2f", elapsedMs / 1000.0);
    }

    private boolean sameBlock(Location a, Location b) {
        if (a == null || b == null || a.getWorld() == null || b.getWorld() == null) {
            return false;
        }
        return a.getWorld().equals(b.getWorld())
                && a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }

    private void ensureConfig() {
        if (dataConfig == null) {
            dataConfig = new YamlConfiguration();
        }
    }

    private void saveFile() {
        if (dataFile == null) {
            dataFile = new File(plugin.getDataFolder(), "data/parkour.yml");
        }
        String serialized = dataConfig.saveToString();
        File target = dataFile;
        Runnable writeTask = () -> {
            synchronized (fileWriteLock) {
                try {
                    if (target.getParentFile() != null && !target.getParentFile().exists()) {
                        target.getParentFile().mkdirs();
                    }
                    Files.writeString(target.toPath(), serialized, StandardCharsets.UTF_8);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "No se pudo guardar data/parkour.yml", e);
                }
            }
        };
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, writeTask);
        } else {
            writeTask.run();
        }
    }
}
