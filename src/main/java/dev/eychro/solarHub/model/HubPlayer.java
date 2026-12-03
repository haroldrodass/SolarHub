package dev.eychro.solarHub.model;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HubPlayer {

    public enum VisibilityMode {
        ALL,
        STAFF,
        NONE
    }

    private final UUID uuid;
    private volatile boolean buildMode;
    private volatile boolean flying;
    private volatile boolean doubleJumpEnabled = true;
    private volatile String language;
    private volatile VisibilityMode visibilityMode = VisibilityMode.ALL;
    private volatile String activeParticleId;
    private volatile String activeHatId;
    private volatile String activePetId;
    private volatile String activeSuitId;
    private final Map<String, String> petNames = new ConcurrentHashMap<>();

    public HubPlayer(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID getUuid() {
        return uuid;
    }

    public boolean isBuildMode() {
        return buildMode;
    }

    public void setBuildMode(boolean buildMode) {
        this.buildMode = buildMode;
    }

    public boolean isFlying() {
        return flying;
    }

    public void setFlying(boolean flying) {
        this.flying = flying;
    }

    public boolean isDoubleJumpEnabled() {
        return doubleJumpEnabled;
    }

    public void setDoubleJumpEnabled(boolean doubleJumpEnabled) {
        this.doubleJumpEnabled = doubleJumpEnabled;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public VisibilityMode getVisibilityMode() {
        return visibilityMode;
    }

    public void setVisibilityMode(VisibilityMode visibilityMode) {
        this.visibilityMode = visibilityMode;
    }

    public String getActiveParticleId() {
        return activeParticleId;
    }

    public void setActiveParticleId(String activeParticleId) {
        this.activeParticleId = activeParticleId;
    }

    public String getActiveHatId() {
        return activeHatId;
    }

    public void setActiveHatId(String activeHatId) {
        this.activeHatId = activeHatId;
    }

    public String getActivePetId() {
        return activePetId;
    }

    public void setActivePetId(String activePetId) {
        this.activePetId = activePetId;
    }

    public String getActiveSuitId() {
        return activeSuitId;
    }

    public void setActiveSuitId(String activeSuitId) {
        this.activeSuitId = activeSuitId;
    }

    public String getPetName(String petId) {
        if (petId == null || petId.isEmpty()) {
            return null;
        }
        return petNames.get(petId.toLowerCase(Locale.ROOT));
    }

    public void setPetName(String petId, String name) {
        if (petId == null || petId.isEmpty()) {
            return;
        }
        String key = petId.toLowerCase(Locale.ROOT);
        if (name == null || name.isEmpty()) {
            petNames.remove(key);
        } else {
            petNames.put(key, name);
        }
    }

    public Map<String, String> getPetNames() {
        return Collections.unmodifiableMap(petNames);
    }

    public String getCustomPetName() {
        return getPetName(activePetId);
    }

    public void setCustomPetName(String customPetName) {
        setPetName(activePetId, customPetName);
    }
}
