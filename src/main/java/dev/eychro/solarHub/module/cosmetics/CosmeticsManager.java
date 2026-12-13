package dev.eychro.solarHub.module.cosmetics;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.Module;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.util.ItemBuilder;
import dev.eychro.solarHub.util.TaskUtil;
import dev.eychro.solarHub.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CosmeticsManager implements Module {

    public record ParticleOption(String id, int slot, Material icon, Particle particle, String defaultName) {
    }

    public record HatOption(String id, int slot, Material material, String defaultName) {
    }

    public record PetOption(String id, int slot, Material icon, EntityType entityType, String defaultName) {
    }

    public record SuitOption(String id, int slot, Color color, String defaultName) {
    }

    public static final List<SuitOption> SUIT_OPTIONS = List.of(
            new SuitOption("solar", 10, Color.fromRGB(252, 183, 92), "&#FCB75C&lTraje Solar"),
            new SuitOption("crimson", 11, Color.fromRGB(220, 45, 45), "&c&lTraje Carmesí"),
            new SuitOption("ocean", 12, Color.fromRGB(40, 160, 235), "&b&lTraje Oceánico"),
            new SuitOption("emerald", 14, Color.fromRGB(45, 200, 95), "&a&lTraje Esmeralda"),
            new SuitOption("galaxy", 15, Color.fromRGB(135, 65, 225), "&5&lTraje Galaxia"),
            new SuitOption("ghost", 16, Color.fromRGB(245, 245, 245), "&f&lTraje Fantasma")
    );

    public static final List<ParticleOption> PARTICLE_OPTIONS = List.of(
            new ParticleOption("flame", 10, Material.BLAZE_POWDER, Particle.FLAME, "&#FCB75C&lFuego"),
            new ParticleOption("heart", 11, Material.RED_DYE, Particle.HEART, "&c&lCorazones"),
            new ParticleOption("note", 12, Material.NOTE_BLOCK, Particle.NOTE, "&d&lNotas Musicales"),
            new ParticleOption("portal", 13, Material.ENDER_PEARL, Particle.PORTAL, "&5&lPortal"),
            new ParticleOption("end_rod", 14, Material.END_ROD, Particle.END_ROD, "&f&lEstrellas"),
            new ParticleOption("happy_villager", 15, Material.EMERALD, Particle.HAPPY_VILLAGER, "&a&lEsmeralda"),
            new ParticleOption("cloud", 16, Material.FEATHER, Particle.CLOUD, "&f&lNubes"),
            new ParticleOption("soul_flame", 21, Material.SOUL_TORCH, Particle.SOUL_FIRE_FLAME, "&b&lFuego de Almas"),
            new ParticleOption("cherry", 23, Material.CHERRY_LEAVES, Particle.CHERRY_LEAVES, "&d&lPétalos de Cerezo")
    );

    public static final List<HatOption> HAT_OPTIONS = List.of(
            new HatOption("astronaut", 10, Material.GLASS, "&b&lCasco Espacial"),
            new HatOption("tnt", 11, Material.TNT, "&c&lTNT"),
            new HatOption("melon", 12, Material.MELON, "&a&lSandía"),
            new HatOption("pumpkin", 13, Material.CARVED_PUMPKIN, "&6&lCalabaza"),
            new HatOption("glowstone", 14, Material.GLOWSTONE, "&e&lPiedra Luminosa"),
            new HatOption("sea_lantern", 15, Material.SEA_LANTERN, "&b&lLinterna del Mar"),
            new HatOption("beacon", 16, Material.BEACON, "&#FCB75C&lFaro Solar"),
            new HatOption("slime", 21, Material.SLIME_BLOCK, "&a&lBloque de Slime"),
            new HatOption("diamond", 23, Material.DIAMOND_BLOCK, "&b&lBloque de Diamante")
    );

    public static final List<PetOption> PET_OPTIONS = List.of(
            new PetOption("wolf", 10, Material.BONE, EntityType.WOLF, "&f&lLobo"),
            new PetOption("cat", 11, Material.COD, EntityType.CAT, "&e&lGato"),
            new PetOption("fox", 12, Material.SWEET_BERRIES, EntityType.FOX, "&6&lZorro"),
            new PetOption("allay", 13, Material.AMETHYST_SHARD, EntityType.ALLAY, "&b&lAllay"),
            new PetOption("parrot", 14, Material.FEATHER, EntityType.PARROT, "&a&lLoro"),
            new PetOption("bee", 15, Material.HONEYCOMB, EntityType.BEE, "&e&lAbeja"),
            new PetOption("axolotl", 16, Material.AXOLOTL_BUCKET, EntityType.AXOLOTL, "&d&lAjolote"),
            new PetOption("panda", 21, Material.BAMBOO, EntityType.PANDA, "&f&lPanda"),
            new PetOption("sniffer", 23, Material.SNIFFER_EGG, EntityType.SNIFFER, "&c&lSniffer")
    );

    private final SolarHub plugin;
    private final ConfigManager configManager;
    private final NamespacedKey petKey;

    private final Map<UUID, Particle> activeParticles = new ConcurrentHashMap<>();
    private final Map<UUID, Material> activeHats = new ConcurrentHashMap<>();
    private final Map<UUID, String> activePetIds = new ConcurrentHashMap<>();
    private final Map<UUID, Component> activePetDisplayNames = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> activePetEntities = new ConcurrentHashMap<>();
    private final Map<UUID, String> activeSuits = new ConcurrentHashMap<>();

    private BukkitTask particleTask;
    private BukkitTask petFollowTask;
    private int petTickCounter = 0;

    public CosmeticsManager(SolarHub plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.petKey = new NamespacedKey(plugin, "solarhub_pet");
    }

    @Override
    public String getName() {
        return "Cosmetics";
    }

    @Override
    public void enable() {
        if (!isEnabled()) {
            return;
        }
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }
        if (petFollowTask != null) {
            petFollowTask.cancel();
            petFollowTask = null;
        }
        particleTask = TaskUtil.runTimer(plugin, () -> {
            for (Map.Entry<UUID, Particle> entry : activeParticles.entrySet()) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player == null || !player.isOnline()) {
                    activeParticles.remove(entry.getKey());
                    continue;
                }
                Particle particle = entry.getValue();
                Location loc = player.getLocation().add(0.0, 1.0, 0.0);
                World world = player.getWorld();
                List<Player> receivers = new java.util.ArrayList<>();
                for (Player viewer : world.getPlayers()) {
                    if (viewer.equals(player) || (viewer.canSee(player) && viewer.getLocation().distanceSquared(loc) <= 1024.0)) {
                        receivers.add(viewer);
                    }
                }
                if (receivers.isEmpty()) {
                    continue;
                }
                if (particle.getDataType() == Void.class) {
                    world.spawnParticle(particle, receivers, player, loc.getX(), loc.getY(), loc.getZ(), 4, 0.35, 0.4, 0.35, 0.01, null);
                } else if (particle.getDataType() == Particle.DustOptions.class) {
                    world.spawnParticle(particle, receivers, player, loc.getX(), loc.getY(), loc.getZ(), 4, 0.35, 0.4, 0.35, 0.01,
                            new Particle.DustOptions(Color.fromRGB(252, 183, 92), 1.0f));
                }
            }
        }, 10L, 10L);

        petTickCounter = 0;
        petFollowTask = TaskUtil.runTimer(plugin, this::tickPets, 1L, 1L);
    }

    @Override
    public void disable() {
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }
        if (petFollowTask != null) {
            petFollowTask.cancel();
            petFollowTask = null;
        }
        for (UUID uuid : activeHats.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                player.getInventory().setHelmet(null);
            }
        }
        for (UUID entityId : activePetEntities.values()) {
            Entity entity = Bukkit.getEntity(entityId);
            if (entity != null) {
                entity.remove();
            }
        }
        for (UUID uuid : activeSuits.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                clearSuitArmor(player);
            }
        }
        cleanupOrphanedPets();
        activeParticles.clear();
        activeHats.clear();
        activePetIds.clear();
        activePetDisplayNames.clear();
        activePetEntities.clear();
        activeSuits.clear();
    }

    public boolean isEnabled() {
        return configManager.isModuleEnabled("cosmetics");
    }

    public void setParticle(Player player, Particle particle) {
        if (particle == null) {
            activeParticles.remove(player.getUniqueId());
        } else if (isEnabled()) {
            activeParticles.put(player.getUniqueId(), particle);
        }
    }

    public Particle getParticle(Player player) {
        return activeParticles.get(player.getUniqueId());
    }

    public void setHat(Player player, Material hatMaterial, String displayName) {
        if (hatMaterial == null) {
            activeHats.remove(player.getUniqueId());
            player.getInventory().setHelmet(null);
            return;
        }
        if (!isEnabled()) {
            return;
        }
        activeHats.put(player.getUniqueId(), hatMaterial);
        player.getInventory().setHelmet(new ItemBuilder(hatMaterial).name(player, displayName).hideFlags().build());
    }

    public Material getHat(Player player) {
        return activeHats.get(player.getUniqueId());
    }

    public void clearPet(Player player) {
        if (player == null) {
            return;
        }
        despawnPet(player.getUniqueId());
        activePetIds.remove(player.getUniqueId());
        activePetDisplayNames.remove(player.getUniqueId());
    }

    public void setPet(Player player, PetOption petOption, String displayName) {
        if (petOption == null) {
            clearPet(player);
            return;
        }
        setPet(player, petOption, TextUtil.format(player, displayName));
    }

    public void setPet(Player player, PetOption petOption, Component displayName) {
        despawnPet(player.getUniqueId());
        if (petOption == null || !isEnabled()) {
            activePetIds.remove(player.getUniqueId());
            return;
        }
        Class<? extends Entity> entityClass = petOption.entityType().getEntityClass();
        if (entityClass == null || player.getWorld() == null) {
            return;
        }
        Location spawnLoc = getPetTargetLocation(player);
        Entity pet = player.getWorld().spawn(spawnLoc, entityClass, spawned -> {
            spawned.setPersistent(false);
            spawned.setInvulnerable(true);
            spawned.setSilent(true);
            spawned.customName(displayName != null ? displayName : Component.empty());
            spawned.setCustomNameVisible(true);
            if (spawned instanceof Ageable ageable) {
                ageable.setBaby();
                ageable.setAgeLock(true);
            }
            if (spawned instanceof LivingEntity living) {
                living.setAI(false);
                living.setCollidable(false);
                living.setCanPickupItems(false);
            }
            spawned.getPersistentDataContainer().set(petKey, PersistentDataType.STRING, player.getUniqueId().toString());
        });
        activePetIds.put(player.getUniqueId(), petOption.id());
        activePetDisplayNames.put(player.getUniqueId(), displayName != null ? displayName : Component.empty());
        activePetEntities.put(player.getUniqueId(), pet.getUniqueId());

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(player) && !viewer.canSee(player)) {
                viewer.hideEntity(plugin, pet);
            }
        }
    }

    public Entity getPetEntity(UUID ownerId) {
        if (ownerId == null) {
            return null;
        }
        UUID entityId = activePetEntities.get(ownerId);
        if (entityId == null) {
            return null;
        }
        Entity pet = Bukkit.getEntity(entityId);
        return (pet != null && pet.isValid()) ? pet : null;
    }

    public void dismountPet(Player player) {
        if (player == null) {
            return;
        }
        Entity pet = getPetEntity(player.getUniqueId());
        if (pet != null && pet.getPassengers().contains(player)) {
            pet.removePassenger(player);
            if (pet instanceof LivingEntity living) {
                living.setAI(false);
                living.setVelocity(new Vector(0, 0, 0));
            }
        }
    }

    public String getPetId(Player player) {
        return activePetIds.get(player.getUniqueId());
    }

    public boolean isPet(Entity entity) {
        return entity != null && entity.getPersistentDataContainer().has(petKey, PersistentDataType.STRING);
    }

    public boolean renamePet(Player player, String newName) {
        UUID entityId = activePetEntities.get(player.getUniqueId());
        if (entityId == null) {
            return false;
        }
        Entity pet = Bukkit.getEntity(entityId);
        if (pet == null || !pet.isValid()) {
            return false;
        }
        Component formatted = TextUtil.colorUserText(newName);
        pet.customName(formatted);
        pet.setCustomNameVisible(true);
        activePetDisplayNames.put(player.getUniqueId(), formatted);
        return true;
    }

    public boolean ridePet(Player player) {
        UUID entityId = activePetEntities.get(player.getUniqueId());
        if (entityId == null) {
            return false;
        }
        Entity pet = Bukkit.getEntity(entityId);
        if (pet == null || !pet.isValid()) {
            return false;
        }
        if (pet.getPassengers().contains(player)) {
            pet.removePassenger(player);
            if (pet instanceof LivingEntity living) {
                living.setAI(false);
                living.setVelocity(new Vector(0, 0, 0));
            }
        } else {
            if (!pet.getWorld().equals(player.getWorld()) || pet.getLocation().distanceSquared(player.getLocation()) > 9.0) {
                pet.teleport(player.getLocation());
            }
            if (pet instanceof LivingEntity living) {
                living.setAI(true);
                if (living instanceof Mob mob) {
                    Bukkit.getMobGoals().removeAllGoals(mob);
                }
            }
            pet.addPassenger(player);
        }
        return true;
    }

    public void setSuit(Player player, SuitOption suit, String displayName) {
        if (suit == null) {
            activeSuits.remove(player.getUniqueId());
            clearSuitArmor(player);
            return;
        }
        if (!isEnabled()) {
            return;
        }
        activeSuits.put(player.getUniqueId(), suit.id());
        player.getInventory().setChestplate(new ItemBuilder(Material.LEATHER_CHESTPLATE)
                .name(player, displayName).leatherColor(suit.color()).hideFlags().build());
        player.getInventory().setLeggings(new ItemBuilder(Material.LEATHER_LEGGINGS)
                .name(player, displayName).leatherColor(suit.color()).hideFlags().build());
        player.getInventory().setBoots(new ItemBuilder(Material.LEATHER_BOOTS)
                .name(player, displayName).leatherColor(suit.color()).hideFlags().build());
    }

    public String getSuitId(Player player) {
        return activeSuits.get(player.getUniqueId());
    }

    public boolean restoreSuitChestplate(Player player, HubPlayer hubPlayer, MessagesManager messages) {
        if (player == null) {
            return false;
        }
        String suitId = activeSuits.get(player.getUniqueId());
        if (suitId == null && hubPlayer != null) {
            suitId = hubPlayer.getActiveSuitId();
        }
        if (suitId == null || !hasSuitPermission(player, suitId)) {
            return false;
        }
        SuitOption opt = findSuitById(suitId);
        if (opt == null) {
            return false;
        }
        String displayName = messages != null
                ? messages.getRaw(player, "menus.suits.items." + opt.id(), opt.defaultName())
                : opt.defaultName();
        player.getInventory().setChestplate(new ItemBuilder(Material.LEATHER_CHESTPLATE)
                .name(player, displayName).leatherColor(opt.color()).hideFlags().build());
        return true;
    }

    private void clearSuitArmor(Player player) {
        org.bukkit.inventory.ItemStack chest = player.getInventory().getChestplate();
        if (chest != null && chest.getType() == Material.LEATHER_CHESTPLATE) {
            player.getInventory().setChestplate(null);
        }
        org.bukkit.inventory.ItemStack legs = player.getInventory().getLeggings();
        if (legs != null && legs.getType() == Material.LEATHER_LEGGINGS) {
            player.getInventory().setLeggings(null);
        }
        org.bukkit.inventory.ItemStack boots = player.getInventory().getBoots();
        if (boots != null && boots.getType() == Material.LEATHER_BOOTS) {
            player.getInventory().setBoots(null);
        }
    }

    public void restorePlayer(Player player, HubPlayer hubPlayer, MessagesManager messages) {
        if (!isEnabled() || player == null || hubPlayer == null) {
            return;
        }

        String particleId = hubPlayer.getActiveParticleId();
        if (particleId != null && hasParticlePermission(player, particleId)) {
            ParticleOption opt = findParticleById(particleId);
            if (opt != null) {
                setParticle(player, opt.particle());
            }
        }

        String hatId = hubPlayer.getActiveHatId();
        if (hatId != null && hasHatPermission(player, hatId)) {
            HatOption opt = findHatById(hatId);
            if (opt != null) {
                String displayName = messages.getRaw(player, "menus.hats.items." + opt.id(), opt.defaultName());
                setHat(player, opt.material(), displayName);
            }
        }

        String petId = hubPlayer.getActivePetId();
        if (petId != null && hasPetPermission(player, petId)) {
            PetOption opt = findPetById(petId);
            if (opt != null) {
                String customName = hubPlayer.getPetName(opt.id());
                Component displayComponent = (customName != null && !customName.isEmpty())
                        ? TextUtil.colorUserText(customName)
                        : TextUtil.format(player, messages.getRaw(player, "menus.pets.items." + opt.id(), opt.defaultName()));
                setPet(player, opt, displayComponent);
            }
        }

        String suitId = hubPlayer.getActiveSuitId();
        if (suitId != null && hasSuitPermission(player, suitId)) {
            SuitOption opt = findSuitById(suitId);
            if (opt != null) {
                String displayName = messages.getRaw(player, "menus.suits.items." + opt.id(), opt.defaultName());
                setSuit(player, opt, displayName);
            }
        }
    }

    public void clearPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        activeParticles.remove(uuid);
        if (activeHats.remove(uuid) != null) {
            player.getInventory().setHelmet(null);
        }
        if (activeSuits.remove(uuid) != null) {
            clearSuitArmor(player);
        }
        activePetIds.remove(uuid);
        activePetDisplayNames.remove(uuid);
        despawnPet(uuid);
    }

    public void handleWorldChange(Player player) {
        if (!isEnabled() || player == null || !player.isOnline()) {
            return;
        }
        dismountPet(player);
        String petId = activePetIds.get(player.getUniqueId());
        if (petId == null) {
            return;
        }
        Entity pet = getPetEntity(player.getUniqueId());
        if (pet != null && pet.isValid()) {
            pet.teleportAsync(getPetTargetLocation(player));
        } else {
            PetOption opt = findPetById(petId);
            if (opt != null) {
                Component name = activePetDisplayNames.getOrDefault(player.getUniqueId(), TextUtil.format(player, opt.defaultName()));
                setPet(player, opt, name);
            }
        }
    }

    public static boolean hasSuitPermission(Player player, String id) {
        return player.hasPermission("solarhub.cosmetics.suits.*")
                || player.hasPermission("solarhub.cosmetics.suits." + id);
    }

    public static SuitOption findSuitById(String id) {
        if (id == null) {
            return null;
        }
        String key = id.toLowerCase(Locale.ROOT);
        for (SuitOption opt : SUIT_OPTIONS) {
            if (opt.id().equals(key)) {
                return opt;
            }
        }
        return null;
    }

    public static boolean hasParticlePermission(Player player, String id) {
        return player.hasPermission("solarhub.cosmetics.particles.*")
                || player.hasPermission("solarhub.cosmetics.particles." + id);
    }

    public static boolean hasHatPermission(Player player, String id) {
        return player.hasPermission("solarhub.cosmetics.hats.*")
                || player.hasPermission("solarhub.cosmetics.hats." + id);
    }

    public static boolean hasPetPermission(Player player, String id) {
        return player.hasPermission("solarhub.cosmetics.pets.*")
                || player.hasPermission("solarhub.cosmetics.pets." + id);
    }

    public static ParticleOption findParticleById(String id) {
        if (id == null) {
            return null;
        }
        String key = id.toLowerCase(Locale.ROOT);
        for (ParticleOption opt : PARTICLE_OPTIONS) {
            if (opt.id().equals(key)) {
                return opt;
            }
        }
        return null;
    }

    public static HatOption findHatById(String id) {
        if (id == null) {
            return null;
        }
        String key = id.toLowerCase(Locale.ROOT);
        for (HatOption opt : HAT_OPTIONS) {
            if (opt.id().equals(key)) {
                return opt;
            }
        }
        return null;
    }

    public static PetOption findPetById(String id) {
        if (id == null) {
            return null;
        }
        String key = id.toLowerCase(Locale.ROOT);
        for (PetOption opt : PET_OPTIONS) {
            if (opt.id().equals(key)) {
                return opt;
            }
        }
        return null;
    }

    private void tickPets() {
        petTickCounter++;
        boolean followTick = (petTickCounter % 4) == 0;

        for (Map.Entry<UUID, UUID> entry : activePetEntities.entrySet()) {
            UUID ownerId = entry.getKey();
            Player owner = Bukkit.getPlayer(ownerId);
            Entity pet = Bukkit.getEntity(entry.getValue());
            if (owner == null || !owner.isOnline()) {
                if (pet != null) {
                    pet.remove();
                }
                activePetEntities.remove(ownerId);
                activePetIds.remove(ownerId);
                activePetDisplayNames.remove(ownerId);
                continue;
            }
            if (pet == null || !pet.isValid()) {
                activePetEntities.remove(ownerId);
                String petId = activePetIds.get(ownerId);
                PetOption opt = findPetById(petId);
                if (opt != null) {
                    Component display = activePetDisplayNames.getOrDefault(ownerId, TextUtil.format(owner, opt.defaultName()));
                    setPet(owner, opt, display);
                }
                continue;
            }

            if (pet.getPassengers().contains(owner)) {
                steerMountedPet(owner, pet);
                continue;
            }

            // If player dismounted (e.g. Shift), restore NoAI cleanly
            if (pet instanceof LivingEntity living && living.hasAI()) {
                living.setAI(false);
                living.setVelocity(new Vector(0, 0, 0));
            }

            if (!followTick) {
                continue;
            }

            Location target = getPetTargetLocation(owner);
            if (!pet.getWorld().equals(target.getWorld())) {
                pet.teleport(target);
                continue;
            }

            double distSq = pet.getLocation().distanceSquared(target);
            if (distSq > 144.0) {
                pet.teleport(target);
            } else if (distSq > 0.36) {
                Location current = pet.getLocation();
                Vector step = target.toVector().subtract(current.toVector()).multiply(0.35);
                Location next = current.add(step);
                next.setYaw(owner.getLocation().getYaw());
                next.setPitch(0.0f);
                pet.teleport(next);
            }
        }
    }

    private void steerMountedPet(Player rider, Entity pet) {
        Input input = rider.getCurrentInput();
        float yaw = rider.getLocation().getYaw();
        pet.setRotation(yaw, 0.0f);

        double forward = (input.isForward() ? 1.0 : 0.0) - (input.isBackward() ? 1.0 : 0.0);
        double strafe = (input.isLeft() ? 1.0 : 0.0) - (input.isRight() ? 1.0 : 0.0);

        double yawRad = Math.toRadians(yaw);
        double sin = Math.sin(yawRad);
        double cos = Math.cos(yawRad);

        double moveX = (-sin * forward) + (cos * strafe);
        double moveZ = (cos * forward) + (sin * strafe);

        double lenSq = moveX * moveX + moveZ * moveZ;
        if (lenSq > 0.0001) {
            double invLen = 0.38 / Math.sqrt(lenSq);
            moveX *= invLen;
            moveZ *= invLen;
        }

        double velY = pet.getVelocity().getY();
        EntityType type = pet.getType();
        boolean flyingPet = type == EntityType.ALLAY || type == EntityType.PARROT || type == EntityType.BEE;

        if (input.isJump()) {
            if (flyingPet) {
                velY = 0.32;
            } else if (pet.isOnGround()) {
                velY = 0.52;
            }
        } else if (flyingPet) {
            velY = Math.max(-0.08, velY * 0.6);
        }

        pet.setVelocity(new Vector(moveX, velY, moveZ));
    }

    private Location getPetTargetLocation(Player owner) {
        Location loc = owner.getLocation();
        double yawRad = Math.toRadians(loc.getYaw());
        double rightX = -Math.cos(yawRad) * 1.15 - Math.sin(yawRad) * -0.85;
        double rightZ = -Math.sin(yawRad) * 1.15 + Math.cos(yawRad) * -0.85;
        Location target = loc.clone().add(rightX, 0.25, rightZ);
        target.setPitch(0.0f);
        return target;
    }

    private void despawnPet(UUID ownerId) {
        UUID entityId = activePetEntities.remove(ownerId);
        if (entityId != null) {
            Entity entity = Bukkit.getEntity(entityId);
            if (entity != null) {
                entity.remove();
            }
        }
    }

    private void cleanupOrphanedPets() {
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getPersistentDataContainer().has(petKey, PersistentDataType.STRING)) {
                    entity.remove();
                }
            }
        }
    }
}
