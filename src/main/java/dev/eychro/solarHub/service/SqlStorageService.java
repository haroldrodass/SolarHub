package dev.eychro.solarHub.service;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.parkour.ParkourManager;
import org.bukkit.Bukkit;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class SqlStorageService implements StorageService {

    private record PlayerSnapshot(
            UUID uuid,
            String language,
            String visibility,
            boolean doubleJump,
            boolean flying,
            String particleId,
            String hatId,
            String petId,
            String suitId,
            String encodedPetNames
    ) {
    }

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final boolean mysql;

    private HikariDataSource dataSource;

    public SqlStorageService(SolarHub plugin, ConfigManager configManager, boolean mysql) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.mysql = mysql;
    }

    @Override
    public void initialize() {
        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("SolarHub-SQL");

        if (mysql) {
            String host = configManager.getConfig().getString("storage.mysql.host", "localhost");
            int port = configManager.getConfig().getInt("storage.mysql.port", 3306);
            String database = configManager.getConfig().getString("storage.mysql.database", "solarhub");
            boolean useSsl = configManager.getConfig().getBoolean("storage.mysql.use-ssl", false);
            String username = configManager.getConfig().getString("storage.mysql.username", "root");
            String password = configManager.getConfig().getString("storage.mysql.password", "");

            hikari.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database
                    + "?useSSL=" + useSsl + "&allowPublicKeyRetrieval=" + (!useSsl)
                    + "&characterEncoding=utf8&useUnicode=true");
            hikari.setUsername(username);
            hikari.setPassword(password);
            hikari.setMaximumPoolSize(10);
            hikari.setMinimumIdle(2);
            hikari.setConnectionTimeout(5000L);
            hikari.setMaxLifetime(1_800_000L);
            hikari.addDataSourceProperty("cachePrepStmts", "true");
            hikari.addDataSourceProperty("prepStmtCacheSize", "250");
            hikari.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        } else {
            File dataDir = new File(plugin.getDataFolder(), "data");
            if (!dataDir.exists()) {
                dataDir.mkdirs();
            }
            File dbFile = new File(dataDir, "solarhub.db");
            hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            hikari.setMaximumPoolSize(1);
            hikari.setConnectionTimeout(5000L);
        }

        try {
            this.dataSource = new HikariDataSource(hikari);
            try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
                st.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS solarhub_players (
                            uuid VARCHAR(36) PRIMARY KEY,
                            language VARCHAR(16),
                            visibility VARCHAR(16) NOT NULL,
                            double_jump BOOLEAN NOT NULL,
                            flying BOOLEAN NOT NULL,
                            particle_id VARCHAR(64),
                            hat_id VARCHAR(64),
                            pet_id VARCHAR(64),
                            suit_id VARCHAR(64),
                            pet_name TEXT
                        )
                        """);
                st.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS solarhub_parkour_records (
                            uuid VARCHAR(36) PRIMARY KEY,
                            player_name VARCHAR(32) NOT NULL,
                            best_time_ms BIGINT NOT NULL
                        )
                        """);
            }
            plugin.getLogger().info("Almacenamiento SQL activado con HikariCP (" + (mysql ? "MySQL" : "SQLite") + ").");
        } catch (Exception e) {
            shutdown();
            throw new IllegalStateException("No se pudo inicializar el almacenamiento SQL", e);
        }
    }

    @Override
    public void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    @Override
    public HubPlayer loadPlayer(UUID uuid) {
        HubPlayer hubPlayer = new HubPlayer(uuid);
        if (dataSource == null) {
            return hubPlayer;
        }
        String sql = "SELECT language, visibility, double_jump, flying, particle_id, hat_id, pet_id, suit_id, pet_name FROM solarhub_players WHERE uuid = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String lang = rs.getString("language");
                    if (lang != null && !lang.isEmpty()) {
                        hubPlayer.setLanguage(lang.toLowerCase(Locale.ROOT));
                    }
                    String vis = rs.getString("visibility");
                    if (vis != null && !vis.isEmpty()) {
                        try {
                            hubPlayer.setVisibilityMode(HubPlayer.VisibilityMode.valueOf(vis.toUpperCase(Locale.ROOT)));
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                    hubPlayer.setDoubleJumpEnabled(rs.getBoolean("double_jump"));
                    hubPlayer.setFlying(rs.getBoolean("flying"));
                    hubPlayer.setActiveParticleId(emptyToNull(rs.getString("particle_id")));
                    hubPlayer.setActiveHatId(emptyToNull(rs.getString("hat_id")));
                    hubPlayer.setActivePetId(emptyToNull(rs.getString("pet_id")));
                    hubPlayer.setActiveSuitId(emptyToNull(rs.getString("suit_id")));
                    decodePetNames(hubPlayer, emptyToNull(rs.getString("pet_name")));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Error cargando jugador " + uuid + " desde SQL", e);
        }
        return hubPlayer;
    }

    @Override
    public void savePlayerAsync(HubPlayer hubPlayer) {
        if (hubPlayer == null || dataSource == null) {
            return;
        }
        PlayerSnapshot snapshot = snapshotPlayer(hubPlayer);
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> writeSnapshot(snapshot));
        } else {
            writeSnapshot(snapshot);
        }
    }

    @Override
    public void savePlayerSync(HubPlayer hubPlayer) {
        if (hubPlayer == null || dataSource == null) {
            return;
        }
        writeSnapshot(snapshotPlayer(hubPlayer));
    }

    private PlayerSnapshot snapshotPlayer(HubPlayer hubPlayer) {
        return new PlayerSnapshot(
                hubPlayer.getUuid(),
                hubPlayer.getLanguage(),
                hubPlayer.getVisibilityMode().name(),
                hubPlayer.isDoubleJumpEnabled(),
                hubPlayer.isFlying(),
                hubPlayer.getActiveParticleId(),
                hubPlayer.getActiveHatId(),
                hubPlayer.getActivePetId(),
                hubPlayer.getActiveSuitId(),
                encodePetNames(hubPlayer)
        );
    }

    private void writeSnapshot(PlayerSnapshot snapshot) {
        if (snapshot == null || dataSource == null) {
            return;
        }
        String sql = mysql
                ? """
                  INSERT INTO solarhub_players (uuid, language, visibility, double_jump, flying, particle_id, hat_id, pet_id, suit_id, pet_name)
                  VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                  ON DUPLICATE KEY UPDATE
                      language = VALUES(language),
                      visibility = VALUES(visibility),
                      double_jump = VALUES(double_jump),
                      flying = VALUES(flying),
                      particle_id = VALUES(particle_id),
                      hat_id = VALUES(hat_id),
                      pet_id = VALUES(pet_id),
                      suit_id = VALUES(suit_id),
                      pet_name = VALUES(pet_name)
                  """
                : """
                  INSERT OR REPLACE INTO solarhub_players (uuid, language, visibility, double_jump, flying, particle_id, hat_id, pet_id, suit_id, pet_name)
                  VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                  """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, snapshot.uuid().toString());
            ps.setString(2, snapshot.language());
            ps.setString(3, snapshot.visibility());
            ps.setBoolean(4, snapshot.doubleJump());
            ps.setBoolean(5, snapshot.flying());
            ps.setString(6, snapshot.particleId());
            ps.setString(7, snapshot.hatId());
            ps.setString(8, snapshot.petId());
            ps.setString(9, snapshot.suitId());
            ps.setString(10, snapshot.encodedPetNames());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Error guardando jugador " + snapshot.uuid() + " en SQL", e);
        }
    }

    @Override
    public boolean supportsSharedParkourRecords() {
        return dataSource != null;
    }

    @Override
    public Map<UUID, ParkourManager.ParkourRecord> loadParkourRecords() {
        Map<UUID, ParkourManager.ParkourRecord> records = new HashMap<>();
        if (dataSource == null) {
            return records;
        }
        String sql = "SELECT uuid, player_name, best_time_ms FROM solarhub_parkour_records";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    String name = rs.getString("player_name");
                    long timeMs = rs.getLong("best_time_ms");
                    if (timeMs >= 0L) {
                        records.put(uuid, new ParkourManager.ParkourRecord(uuid, name, timeMs));
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Error cargando récords de parkour desde SQL", e);
        }
        return records;
    }

    @Override
    public void saveParkourRecordAsync(ParkourManager.ParkourRecord record) {
        if (record == null || dataSource == null) {
            return;
        }
        Runnable task = () -> {
            String sql = mysql
                    ? """
                      INSERT INTO solarhub_parkour_records (uuid, player_name, best_time_ms)
                      VALUES (?, ?, ?)
                      ON DUPLICATE KEY UPDATE
                          player_name = VALUES(player_name),
                          best_time_ms = LEAST(best_time_ms, VALUES(best_time_ms))
                      """
                    : """
                      INSERT INTO solarhub_parkour_records (uuid, player_name, best_time_ms)
                      VALUES (?, ?, ?)
                      ON CONFLICT(uuid) DO UPDATE SET
                          player_name = excluded.player_name,
                          best_time_ms = MIN(best_time_ms, excluded.best_time_ms)
                      """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, record.uuid().toString());
                ps.setString(2, record.playerName());
                ps.setLong(3, record.timeMs());
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.WARNING, "Error guardando récord de parkour en SQL", e);
            }
        };

        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        } else {
            task.run();
        }
    }

    @Override
    public void saveString(UUID uuid, String key, String value) {
        // Handled through typed HubPlayer columns
    }

    @Override
    public String loadString(UUID uuid, String key) {
        return null;
    }

    private String encodePetNames(HubPlayer hubPlayer) {
        if (hubPlayer.getPetNames().isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : hubPlayer.getPetNames().entrySet()) {
            if (!sb.isEmpty()) {
                sb.append('\n');
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue().replace('\n', ' '));
        }
        return sb.toString();
    }

    private void decodePetNames(HubPlayer hubPlayer, String raw) {
        if (raw == null) {
            return;
        }
        if (raw.contains("=")) {
            for (String line : raw.split("\n")) {
                int eq = line.indexOf('=');
                if (eq > 0 && eq + 1 < line.length()) {
                    hubPlayer.setPetName(line.substring(0, eq), line.substring(eq + 1));
                }
            }
        } else if (hubPlayer.getActivePetId() != null) {
            hubPlayer.setPetName(hubPlayer.getActivePetId(), raw);
        }
    }

    private String emptyToNull(String value) {
        return (value == null || value.isEmpty()) ? null : value;
    }
}
