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

public class SuitsMenu extends Menu {

    private final HubManager hubManager;

    public SuitsMenu(Player player, HubManager hubManager) {
        super(
                player,
                hubManager.getMessagesManager().getRaw(
                        player,
                        "menus.suits.title",
                        "&#FCB75C&lS&#FDC377&lo&#FDCF92&ll&#FEDBAE&la&#FEE7C9&lr&#FFF3E4&lH&#FFFFFF&lub &8| &7Trajes"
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
        String current = cosmetics.getSuitId(player);

        for (CosmeticsManager.SuitOption opt : CosmeticsManager.SUIT_OPTIONS) {
            boolean unlocked = CosmeticsManager.hasSuitPermission(player, opt.id());
            boolean active = opt.id().equals(current);
            String displayName = messages.getRaw(player, "menus.suits.items." + opt.id(), opt.defaultName());

            List<String> lore;
            if (!unlocked) {
                lore = messages.getRawList(player, "menus.suits.locked-lore", List.of("", "&cNo tienes permiso."));
            } else if (active) {
                lore = messages.getRawList(player, "menus.suits.active-lore", List.of("", "&aActualmente equipado"));
            } else {
                lore = messages.getRawList(player, "menus.suits.select-lore", List.of("", "&#FCB75C▶ Clic para equipar"));
            }

            setItem(opt.slot(), new ItemBuilder(Material.LEATHER_CHESTPLATE)
                    .leatherColor(opt.color())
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
                cosmetics.setSuit(player, opt, displayName);
                hubPlayer.setActiveSuitId(opt.id());
                hubManager.getPlayerDataService().save(hubPlayer);
                SoundUtil.play(player, Sound.ITEM_ARMOR_EQUIP_LEATHER, 0.8f, 1.2f);
                String raw = messages.getRaw(player, "cosmetic-suit-set", "%prefix%&aTraje equipado: %cosmetic%&a.")
                        .replace("%prefix%", messages.getPrefix(player))
                        .replace("%cosmetic%", displayName);
                player.sendMessage(TextUtil.format(player, raw));
                refresh();
            });
        }

        setItem(30, new ItemBuilder(Material.BARRIER)
                .name(player, messages.getRaw(player, "menus.suits.clear", "&cQuitar Traje"))
                .hideFlags()
                .build(), event -> {
            cosmetics.setSuit(player, null, null);
            hubPlayer.setActiveSuitId(null);
            hubManager.getPlayerDataService().save(hubPlayer);
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            player.sendMessage(messages.get(player, "cosmetic-suit-cleared", "%prefix%&cTe has quitado el traje."));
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
