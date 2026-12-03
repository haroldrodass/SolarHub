package dev.eychro.solarHub.service;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.model.HubPlayer;
import org.bukkit.Bukkit;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Level;

public class SqlStorageService implements StorageService {

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final boolean mysql;

    private Connection connection;
    private String jdbcUrl;
    private String username;
    private String password;

    public SqlStorageService(SolarHub plugin, ConfigManager configManager, boolean mysql) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.mysql = mysql;
    }

    @Override
    public void initialize() {
        if (mysql) {
            String host = configManager.getConfig().getString("storage.mysql.host", "localhost");
            int port = configManager.getConfig().getInt("storage.mysql.port", 3306);
            String database = configManager.getConfig().getString("storage.mysql.database", "solarhub");
            boolean useSsl = configManager.getConfig().getBoolean("storage.mysql.use-ssl", false);
            this.username = configManager.getConfig().getString("storage.mysql.username", "root");
            this.password = configManager.getConfig().getString("storage.mysql.password", "");
            this.jdbcUrl = "jdbc:mysql://" + host + ":" + port + "/" + database
                    + "?useSSL=" + useSsl + "&autoReconnect=true&characterEncoding=utf8";
        } else {
            File dataDir = new File(plugin.getDataFolder(), "data");
            if (!dataDir.exists()) {
                dataDir.mkdirs();
            }
            File dbFile = new File(dataDir, "solarhub.db");
            this.jdbcUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();
        }

        try {
            openConnection();
            try (Statement st = connection.createStatement()) {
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
            }
            plugin.getLogger().info("Almacenamiento SQL activado (" + (mysql ? "MySQL" : "SQLite") + ").");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo inicializar el almacenamiento SQL", e);
        }
    }

    private synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            openConnection();
        }
        return connection;
    }

    private void openConnection() throws SQLException {
        if (mysql) {
            this.connection = DriverManager.getConnection(jdbcUrl, username, password);
        } else {
            this.connection = DriverManager.getConnection(jdbcUrl);
        }
    }

    @Override
    public synchronized void shutdown() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.WARNING, "Error cerrando conexión SQL", e);
            }
            connection = null;
        }
    }

    @Override
    public synchronized HubPlayer loadPlayer(UUID uuid) {
        HubPlayer hubPlayer = new HubPlayer(uuid);
        String sql = "SELECT language, visibility, double_jump, flying, particle_id, hat_id, pet_id, suit_id, pet_name FROM solarhub_players WHERE uuid = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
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
        if (hubPlayer == null) {
            return;
        }
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> savePlayerSync(hubPlayer));
        } else {
            savePlayerSync(hubPlayer);
        }
    }

    @Override
    public synchronized void savePlayerSync(HubPlayer hubPlayer) {
        if (hubPlayer == null) {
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

        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, hubPlayer.getUuid().toString());
            ps.setString(2, hubPlayer.getLanguage());
            ps.setString(3, hubPlayer.getVisibilityMode().name());
            ps.setBoolean(4, hubPlayer.isDoubleJumpEnabled());
            ps.setBoolean(5, hubPlayer.isFlying());
            ps.setString(6, hubPlayer.getActiveParticleId());
            ps.setString(7, hubPlayer.getActiveHatId());
            ps.setString(8, hubPlayer.getActivePetId());
            ps.setString(9, hubPlayer.getActiveSuitId());
            ps.setString(10, encodePetNames(hubPlayer));
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Error guardando jugador " + hubPlayer.getUuid() + " en SQL", e);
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
        for (java.util.Map.Entry<String, String> entry : hubPlayer.getPetNames().entrySet()) {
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
