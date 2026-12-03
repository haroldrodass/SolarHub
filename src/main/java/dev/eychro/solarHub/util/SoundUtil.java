package dev.eychro.solarHub.util;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class SoundUtil {

    private static final Map<String, Optional<Sound>> CACHE = new ConcurrentHashMap<>();

    private SoundUtil() {
    }

    public static void play(Player player, String soundName, float volume, float pitch) {
        if (player == null || soundName == null || soundName.isEmpty()) {
            return;
        }
        Sound sound = resolve(soundName);
        if (sound != null) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }

    public static void play(Player player, Sound sound, float volume, float pitch) {
        if (player == null || sound == null) {
            return;
        }
        player.playSound(player.getLocation(), sound, volume, pitch);
    }

    private static Sound resolve(String soundName) {
        String normalized = soundName.trim().toLowerCase(Locale.ROOT);
        return CACHE.computeIfAbsent(normalized, SoundUtil::lookupSound).orElse(null);
    }

    private static Optional<Sound> lookupSound(String normalized) {
        Registry<Sound> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.SOUND_EVENT);

        NamespacedKey directKey = NamespacedKey.fromString(normalized);
        if (directKey != null) {
            Sound direct = registry.get(directKey);
            if (direct != null) {
                return Optional.of(direct);
            }
        }

        if (!normalized.contains(".") && normalized.contains("_")) {
            NamespacedKey dottedKey = NamespacedKey.fromString(normalized.replace('_', '.'));
            if (dottedKey != null) {
                Sound dotted = registry.get(dottedKey);
                if (dotted != null) {
                    return Optional.of(dotted);
                }
            }
            for (Sound candidate : registry) {
                NamespacedKey candidateKey = registry.getKey(candidate);
                if (candidateKey != null && candidateKey.getKey().replace('.', '_').equals(normalized)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }
}
