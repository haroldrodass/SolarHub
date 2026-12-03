package dev.eychro.solarHub.hook;

import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.parkour.ParkourManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public class SolarHubExpansion extends PlaceholderExpansion {

    private final HubManager hubManager;

    public SolarHubExpansion(HubManager hubManager) {
        this.hubManager = hubManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "solarhub";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Eychro";
    }

    @Override
    public @NotNull String getVersion() {
        return hubManager.getPlugin().getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        String key = params.toLowerCase(Locale.ROOT);
        Player player = offlinePlayer != null ? offlinePlayer.getPlayer() : null;
        HubPlayer hubPlayer = offlinePlayer != null ? hubManager.getPlayerDataService().get(offlinePlayer.getUniqueId()) : null;

        if (key.startsWith("parkour_top_")) {
            return resolveParkourTop(key);
        }

        return switch (key) {
            case "online" -> String.valueOf(Bukkit.getOnlinePlayers().size());
            case "network_online" -> String.valueOf(hubManager.getProxyService().getNetworkOnline());
            case "language" -> hubManager.getMessagesManager().getEffectiveLanguage(player).toUpperCase(Locale.ROOT);
            case "visibility" -> hubPlayer != null ? hubPlayer.getVisibilityMode().name() : "ALL";
            case "flying" -> String.valueOf(hubPlayer != null && hubPlayer.isFlying());
            case "doublejump" -> String.valueOf(hubPlayer == null || hubPlayer.isDoubleJumpEnabled());
            case "queue_server" -> {
                String server = player != null ? hubManager.getQueueManager().getQueuedServer(player) : null;
                yield server != null ? server : "Ninguna";
            }
            case "queue_pos" -> {
                int pos = player != null ? hubManager.getQueueManager().getPosition(player) : -1;
                yield pos > 0 ? String.valueOf(pos) : "-";
            }
            case "parkour_best" -> {
                long best = offlinePlayer != null ? hubManager.getParkourManager().getBestTime(offlinePlayer.getUniqueId()) : -1L;
                yield best >= 0L ? ParkourManager.formatTime(best) + "s" : "--";
            }
            case "parkour_in_course" -> String.valueOf(player != null && hubManager.getParkourManager().isInParkour(player));
            case "cosmetic_particle" -> hubPlayer != null && hubPlayer.getActiveParticleId() != null ? hubPlayer.getActiveParticleId() : "none";
            case "cosmetic_hat" -> hubPlayer != null && hubPlayer.getActiveHatId() != null ? hubPlayer.getActiveHatId() : "none";
            case "cosmetic_pet" -> hubPlayer != null && hubPlayer.getActivePetId() != null ? hubPlayer.getActivePetId() : "none";
            case "cosmetic_suit" -> hubPlayer != null && hubPlayer.getActiveSuitId() != null ? hubPlayer.getActiveSuitId() : "none";
            default -> null;
        };
    }

    private String resolveParkourTop(String key) {
        // parkour_top_<1-10>_name or parkour_top_<1-10>_time
        String rest = key.substring("parkour_top_".length());
        int underscore = rest.indexOf('_');
        if (underscore <= 0) {
            return null;
        }
        int rank;
        try {
            rank = Integer.parseInt(rest.substring(0, underscore));
        } catch (NumberFormatException e) {
            return null;
        }
        if (rank < 1 || rank > 10) {
            return null;
        }
        String field = rest.substring(underscore + 1);
        List<ParkourManager.ParkourRecord> top = hubManager.getParkourManager().getTopRecords(rank);
        if (top.size() < rank) {
            return field.equals("name") ? "---" : "--";
        }
        ParkourManager.ParkourRecord record = top.get(rank - 1);
        return switch (field) {
            case "name" -> record.playerName();
            case "time" -> ParkourManager.formatTime(record.timeMs()) + "s";
            default -> null;
        };
    }
}
