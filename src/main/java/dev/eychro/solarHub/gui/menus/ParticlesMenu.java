package dev.eychro.solarHub.gui.menus;

import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.gui.Menu;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.module.cosmetics.CosmeticsManager;
import dev.eychro.solarHub.util.ItemBuilder;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

public class ParticlesMenu extends Menu {

    private final HubManager hubManager;

    public ParticlesMenu(Player player, HubManager hubManager) {
        super(
                player,
                hubManager.getMessagesManager().getRaw(
                        player,
                        "menus.particles.title",
                        "&#FCB75C&lS&#FDC377&lo&#FDCF92&ll&#FEDBAE&la&#FEE7C9&lr&#FFF3E4&lH&#FFFFFF&lub &8| &7Partículas"
                ),
                36
        );
        this.hubManager = hubManager;
    }

    @Override
    public void build() {
        MessagesManager messages = hubManager.getMessagesManager();
        CosmeticsManager cosmetics = hubManager.getCosmeticsManager();
        HubPlayer hubPlayer = hubManager.getPlayerDataService().getOrCreate(player);
        Particle current = cosmetics.getParticle(player);

        for (CosmeticsManager.ParticleOption opt : CosmeticsManager.PARTICLE_OPTIONS) {
            boolean unlocked = CosmeticsManager.hasParticlePermission(player, opt.id());
            boolean active = current == opt.particle();
            String displayName = messages.getRaw(player, "menus.particles.items." + opt.id(), opt.defaultName());

            List<String> lore;
            if (!unlocked) {
                lore = messages.getRawList(player, "menus.particles.locked-lore", List.of("", "&cNo tienes permiso."));
            } else if (active) {
                lore = messages.getRawList(player, "menus.particles.active-lore", List.of("", "&aActualmente activa"));
            } else {
                lore = messages.getRawList(player, "menus.particles.select-lore", List.of("", "&#FCB75C▶ Clic para activar"));
            }

            setItem(opt.slot(), new ItemBuilder(opt.icon())
                    .name(player, displayName)
                    .lore(player, lore)
                    .glow(active)
                    .hideFlags()
                    .build(), event -> {
                if (!unlocked) {
                    SoundUtil.play(player, Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
                    player.sendMessage(messages.get(player, "cosmetic-no-permission", "%prefix%&cNo tienes permiso para usar este cosmético."));
                    return;
                }
                cosmetics.setParticle(player, opt.particle());
                hubPlayer.setActiveParticleId(opt.id());
                hubManager.getPlayerDataService().save(hubPlayer);
                SoundUtil.play(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
                String raw = messages.getRaw(player, "cosmetic-particle-set", "%prefix%&aPartícula activada: %cosmetic%&a.")
                        .replace("%prefix%", messages.getPrefix(player))
                        .replace("%cosmetic%", displayName);
                player.sendMessage(TextUtil.format(player, raw));
                refresh();
            });
        }

        setItem(30, new ItemBuilder(Material.BARRIER)
                .name(player, messages.getRaw(player, "menus.particles.clear", "&cQuitar Partícula"))
                .hideFlags()
                .build(), event -> {
            cosmetics.setParticle(player, null);
            hubPlayer.setActiveParticleId(null);
            hubManager.getPlayerDataService().save(hubPlayer);
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            player.sendMessage(messages.get(player, "cosmetic-particle-cleared", "%prefix%&cHas desactivado tu partícula."));
            refresh();
        });

        setItem(32, new ItemBuilder(Material.ARROW)
                .name(player, messages.getRaw(player, "menus.back", "&7Volver"))
                .hideFlags()
                .build(), event -> {
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            hubManager.getMenuManager().openCosmetics(player);
        });

        fillEmpty(new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").hideFlags().build());
    }
}
