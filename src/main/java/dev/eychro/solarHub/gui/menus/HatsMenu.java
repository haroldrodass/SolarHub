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

public class HatsMenu extends Menu {

    private final HubManager hubManager;

    public HatsMenu(Player player, HubManager hubManager) {
        super(
                player,
                hubManager.getMessagesManager().getRaw(
                        player,
                        "menus.hats.title",
                        "&#FCB75C&lS&#FDC377&lo&#FDCF92&ll&#FEDBAE&la&#FEE7C9&lr&#FFF3E4&lH&#FFFFFF&lub &8| &7Sombreros"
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
        Material current = cosmetics.getHat(player);

        for (CosmeticsManager.HatOption opt : CosmeticsManager.HAT_OPTIONS) {
            boolean unlocked = CosmeticsManager.hasHatPermission(player, opt.id());
            boolean active = current == opt.material();
            String displayName = messages.getRaw(player, "menus.hats.items." + opt.id(), opt.defaultName());

            List<String> lore;
            if (!unlocked) {
                lore = messages.getRawList(player, "menus.hats.locked-lore", List.of("", "&cNo tienes permiso."));
            } else if (active) {
                lore = messages.getRawList(player, "menus.hats.active-lore", List.of("", "&aActualmente equipado"));
            } else {
                lore = messages.getRawList(player, "menus.hats.select-lore", List.of("", "&#FCB75C▶ Clic para equipar"));
            }

            setItem(opt.slot(), new ItemBuilder(opt.material())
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
                cosmetics.setHat(player, opt.material(), displayName);
                hubPlayer.setActiveHatId(opt.id());
                hubManager.getPlayerDataService().save(hubPlayer);
                SoundUtil.play(player, Sound.ITEM_ARMOR_EQUIP_GENERIC, 0.8f, 1.2f);
                String raw = messages.getRaw(player, "cosmetic-hat-set", "%prefix%&aSombrero equipado: %cosmetic%&a.")
                        .replace("%prefix%", messages.getPrefix(player))
                        .replace("%cosmetic%", displayName);
                player.sendMessage(TextUtil.format(player, raw));
                refresh();
            });
        }

        setItem(30, new ItemBuilder(Material.BARRIER)
                .name(player, messages.getRaw(player, "menus.hats.clear", "&cQuitar Sombrero"))
                .hideFlags()
                .build(), event -> {
            cosmetics.setHat(player, null, null);
            hubPlayer.setActiveHatId(null);
            hubManager.getPlayerDataService().save(hubPlayer);
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            player.sendMessage(messages.get(player, "cosmetic-hat-cleared", "%prefix%&cTe has quitado el sombrero."));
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
