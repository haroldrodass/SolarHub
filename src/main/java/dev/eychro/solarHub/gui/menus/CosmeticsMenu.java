package dev.eychro.solarHub.gui.menus;

import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.gui.Menu;
import dev.eychro.solarHub.util.ItemBuilder;
import dev.eychro.solarHub.util.SoundUtil;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

public class CosmeticsMenu extends Menu {

    private final HubManager hubManager;

    public CosmeticsMenu(Player player, HubManager hubManager) {
        super(
                player,
                hubManager.getMessagesManager().getRaw(
                        player,
                        "menus.cosmetics.title",
                        "&#FCB75C&lS&#FDC377&lo&#FDCF92&ll&#FEDBAE&la&#FEE7C9&lr&#FFF3E4&lH&#FFFFFF&lub &8| &7Cosméticos"
                ),
                27
        );
        this.hubManager = hubManager;
    }

    @Override
    public void build() {
        MessagesManager messages = hubManager.getMessagesManager();

        setItem(10, new ItemBuilder(Material.BLAZE_POWDER)
                .name(player, messages.getRaw(player, "menus.cosmetics.particles.name", "&#FCB75C&lPartículas"))
                .lore(player, messages.getRawList(
                        player,
                        "menus.cosmetics.particles.lore",
                        List.of("&7Efectos visuales alrededor", "&7de tu personaje.", "", "&#FCB75C▶ Clic para abrir")
                ))
                .hideFlags()
                .build(), event -> {
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            hubManager.getMenuManager().openParticles(player);
        });

        setItem(12, new ItemBuilder(Material.BONE)
                .name(player, messages.getRaw(player, "menus.cosmetics.pets.name", "&#FCB75C&lMascotas"))
                .lore(player, messages.getRawList(
                        player,
                        "menus.cosmetics.pets.lore",
                        List.of("&7Compañeros exclusivos que te", "&7siguen por todo el Hub.", "", "&#FCB75C▶ Clic para abrir")
                ))
                .hideFlags()
                .build(), event -> {
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            hubManager.getMenuManager().openPets(player);
        });

        setItem(14, new ItemBuilder(Material.LEATHER_HELMET)
                .name(player, messages.getRaw(player, "menus.cosmetics.hats.name", "&#FCB75C&lSombreros"))
                .lore(player, messages.getRawList(
                        player,
                        "menus.cosmetics.hats.lore",
                        List.of("&7Personaliza tu apariencia", "&7con sombreros exclusivos.", "", "&#FCB75C▶ Clic para abrir")
                ))
                .hideFlags()
                .build(), event -> {
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            hubManager.getMenuManager().openHats(player);
        });

        setItem(16, new ItemBuilder(Material.LEATHER_CHESTPLATE)
                .leatherColor(org.bukkit.Color.fromRGB(252, 183, 92))
                .name(player, messages.getRaw(player, "menus.cosmetics.suits.name", "&#FCB75C&lTrajes"))
                .lore(player, messages.getRawList(
                        player,
                        "menus.cosmetics.suits.lore",
                        List.of("&7Armaduras de colores exclusivos", "&7para destacar en el Hub.", "", "&#FCB75C▶ Clic para abrir")
                ))
                .hideFlags()
                .build(), event -> {
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            hubManager.getMenuManager().openSuits(player);
        });

        setItem(22, new ItemBuilder(Material.ARROW)
                .name(player, messages.getRaw(player, "menus.cosmetics.close", "&cCerrar"))
                .hideFlags()
                .build(), event -> {
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            player.closeInventory();
        });

        fillEmpty(new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").hideFlags().build());
    }
}
