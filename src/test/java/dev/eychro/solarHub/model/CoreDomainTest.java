package dev.eychro.solarHub.model;

import dev.eychro.solarHub.module.cosmetics.CosmeticsManager;
import dev.eychro.solarHub.module.parkour.ParkourManager;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreDomainTest {

    @Test
    void hubPlayerDefaultsAndPerPetNamesWork() {
        UUID uuid = UUID.randomUUID();
        HubPlayer player = new HubPlayer(uuid);

        assertEquals(uuid, player.getUuid());
        assertEquals(HubPlayer.VisibilityMode.ALL, player.getVisibilityMode());
        assertTrue(player.isDoubleJumpEnabled());
        assertFalse(player.isFlying());
        assertFalse(player.isBuildMode());

        player.setPetName("WOLF", "&6Rex");
        assertEquals("&6Rex", player.getPetName("wolf"));
        assertThrows(UnsupportedOperationException.class, () -> player.getPetNames().put("cat", "Milo"));

        player.setPetName("wolf", "");
        assertNull(player.getPetName("wolf"));
    }

    @Test
    void parkourFormatTimeFormatsMillisecondsCorrectly() {
        assertEquals("--", ParkourManager.formatTime(-1L));
        assertEquals("0.00", ParkourManager.formatTime(0L));
        assertEquals("12.35", ParkourManager.formatTime(12_345L));
    }

    @Test
    void cosmeticLookupsAreCaseInsensitiveAndSafe() {
        assertNotNull(CosmeticsManager.findParticleById("FLAME"));
        assertNotNull(CosmeticsManager.findHatById("Astronaut"));
        assertNotNull(CosmeticsManager.findPetById("ALLAY"));
        assertNotNull(CosmeticsManager.findSuitById("Solar"));
        assertNull(CosmeticsManager.findPetById(null));
        assertNull(CosmeticsManager.findPetById("nonexistent"));
    }
}
