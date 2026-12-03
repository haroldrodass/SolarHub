package dev.eychro.solarHub.hook;

import de.oliver.fancynpcs.api.FancyNpcsPlugin;
import de.oliver.fancynpcs.api.Npc;
import de.oliver.fancynpcs.api.NpcData;
import de.oliver.fancynpcs.api.NpcManager;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;

import java.util.UUID;

public class FancyNpcsHook {

    public boolean createNpc(String name, UUID creatorId, Location location, String displayName, EntityType entityType) {
        if (name == null || name.isEmpty() || location == null || location.getWorld() == null) {
            return false;
        }
        NpcManager manager = FancyNpcsPlugin.get().getNpcManager();
        Npc existing = manager.getNpc(name);
        if (existing != null) {
            existing.removeForAll();
            manager.removeNpc(existing);
        }

        NpcData data = new NpcData(name, creatorId, location);
        if (displayName != null && !displayName.isEmpty()) {
            data.setDisplayName(displayName);
        }
        if (entityType != null) {
            data.setType(entityType);
        }
        data.setTurnToPlayer(true);

        Npc npc = FancyNpcsPlugin.get().getNpcAdapter().apply(data);
        manager.registerNpc(npc);
        npc.create();
        npc.spawnForAll();
        return true;
    }

    public boolean removeNpc(String name) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        NpcManager manager = FancyNpcsPlugin.get().getNpcManager();
        Npc npc = manager.getNpc(name);
        if (npc == null) {
            return false;
        }
        npc.removeForAll();
        manager.removeNpc(npc);
        return true;
    }

    public boolean exists(String name) {
        return name != null && !name.isEmpty() && FancyNpcsPlugin.get().getNpcManager().getNpc(name) != null;
    }
}
