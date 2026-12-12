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
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

public class PetsMenu extends Menu {

    private final HubManager hubManager;

    public PetsMenu(Player player, HubManager hubManager) {
        super(
                player,
                hubManager.getMessagesManager().getRaw(
                        player,
                        "menus.pets.title",
                        "&#FCB75C&lS&#FDC377&lo&#FDCF92&ll&#FEDBAE&la&#FEE7C9&lr&#FFF3E4&lH&#FFFFFF&lub &8| &7Mascotas"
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
        String current = cosmetics.getPetId(player);

        for (CosmeticsManager.PetOption opt : CosmeticsManager.PET_OPTIONS) {
            boolean unlocked = CosmeticsManager.hasPetPermission(player, opt.id());
            boolean active = opt.id().equals(current);
            String defaultName = messages.getRaw(player, "menus.pets.items." + opt.id(), opt.defaultName());
            String customName = hubPlayer.getPetName(opt.id());
            boolean isCustomName = customName != null && !customName.isEmpty();
            net.kyori.adventure.text.Component petDisplayComponent = isCustomName
                    ? TextUtil.colorUserText(customName)
                    : TextUtil.format(player, defaultName);

            List<String> lore;
            if (!unlocked) {
                lore = messages.getRawList(player, "menus.pets.locked-lore", List.of("", "&cNo tienes permiso."));
            } else if (active) {
                lore = messages.getRawList(player, "menus.pets.active-lore", List.of("", "&aActualmente activa"));
            } else {
                lore = messages.getRawList(player, "menus.pets.select-lore", List.of("", "&#FCB75C▶ Clic para invocar"));
            }

            setItem(opt.slot(), new ItemBuilder(opt.icon())
                    .name(petDisplayComponent)
                    .lore(player, lore)
                    .glow(active)
                    .hideFlags()
                    .build(), event -> {
                if (!unlocked) {
                    SoundUtil.play(player, Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
                    player.sendMessage(messages.get(player, "cosmetic-no-permission", "%prefix%&cNo tienes permiso para usar este cosmético."));
                    return;
                }
                cosmetics.setPet(player, opt, petDisplayComponent);
                hubPlayer.setActivePetId(opt.id());
                hubManager.getPlayerDataService().save(hubPlayer);
                SoundUtil.play(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
                String raw = messages.getRaw(player, "cosmetic-pet-set", "%prefix%&aMascota invocada: %cosmetic%&a.")
                        .replace("%prefix%", messages.getPrefix(player));
                player.sendMessage(TextUtil.formatWithComponent(player, raw, "%cosmetic%", petDisplayComponent));
                refresh();
            });
        }

        setItem(30, new ItemBuilder(Material.BARRIER)
                .name(player, messages.getRaw(player, "menus.pets.clear", "&cQuitar Mascota"))
                .hideFlags()
                .build(), event -> {
            cosmetics.clearPet(player);
            hubPlayer.setActivePetId(null);
            hubManager.getPlayerDataService().save(hubPlayer);
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            player.sendMessage(messages.get(player, "cosmetic-pet-cleared", "%prefix%&cHas guardado tu mascota."));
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
