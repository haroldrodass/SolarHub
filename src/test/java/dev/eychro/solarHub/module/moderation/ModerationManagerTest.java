package dev.eychro.solarHub.module.moderation;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModerationManagerTest {

    private static final Set<String> BLOCKED = Set.of("pl", "plugins", "ver", "version", "about", "?");

    @Test
    void blocksStandardAndNamespacedAndSlashBypassCommands() {
        assertTrue(ModerationManager.isBlockedLabel("/pl", BLOCKED));
        assertTrue(ModerationManager.isBlockedLabel("//pl", BLOCKED));
        assertTrue(ModerationManager.isBlockedLabel("/   plugins", BLOCKED));
        assertTrue(ModerationManager.isBlockedLabel("BUKKIT:VER", BLOCKED));
        assertTrue(ModerationManager.isBlockedLabel("/a:b:version", BLOCKED));
        assertTrue(ModerationManager.isBlockedLabel("/?", BLOCKED));
    }

    @Test
    void allowsNonBlockedAndBlankInputsSafely() {
        assertFalse(ModerationManager.isBlockedLabel("/spawn", BLOCKED));
        assertFalse(ModerationManager.isBlockedLabel("/solarhub:hub", BLOCKED));
        assertFalse(ModerationManager.isBlockedLabel("/", BLOCKED));
        assertFalse(ModerationManager.isBlockedLabel("   ", BLOCKED));
        assertFalse(ModerationManager.isBlockedLabel(null, BLOCKED));
    }
}
