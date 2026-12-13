package dev.eychro.solarHub.gui.menus;

import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.core.HubManager;
import dev.eychro.solarHub.gui.Menu;
import dev.eychro.solarHub.model.HubPlayer;
import dev.eychro.solarHub.util.ItemBuilder;
import dev.eychro.solarHub.util.Permissions;
import dev.eychro.solarHub.util.SoundUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class SettingsMenu extends Menu {

    private final HubManager hubManager;

    public SettingsMenu(Player player, HubManager hubManager) {
        super(
                player,
                hubManager.getMessagesManager().getRaw(
                        player,
                        "menus.settings.title",
                        "&#FCB75C&lS&#FDC377&lo&#FDCF92&ll&#FEDBAE&la&#FEE7C9&lr&#FFF3E4&lH&#FFFFFF&lub &8| &7Perfil"
                ),
                27
        );
        this.hubManager = hubManager;
    }

    @Override
    public void build() {
        HubPlayer hubPlayer = hubManager.getPlayerDataService().getOrCreate(player);
        MessagesManager messages = hubManager.getMessagesManager();
        String currentLang = messages.getEffectiveLanguage(player).toUpperCase(Locale.ROOT);

        // 0. Cabeza del jugador (slot 4)
        List<String> profileLore = messages.getRawList(
                player,
                "menus.settings.profile.lore",
                List.of("&7Jugador: &f%player%", "&7Idioma: &#FCB75C%lang%", "", "&7Personaliza tu experiencia en el Hub.")
        ).stream().map(line -> line.replace("%lang%", currentLang)).toList();

        setItem(4, new ItemBuilder(Material.PLAYER_HEAD)
                .skullOwner(player)
                .name(player, messages.getRaw(player, "menus.settings.profile.name", "&#FCB75C&l%player%"))
                .lore(player, profileLore)
                .hideFlags()
                .build());

        // 1. Visibilidad (slot 10)
        String visLabel = switch (hubPlayer.getVisibilityMode()) {
            case ALL -> messages.getRaw(player, "menus.settings.visibility.all", "&aTodos");
            case STAFF -> messages.getRaw(player, "menus.settings.visibility.staff", "&eSolo Staff");
            case NONE -> messages.getRaw(player, "menus.settings.visibility.none", "&cNadie");
        };
        List<String> visLore = messages.getRawList(
                player,
                "menus.settings.visibility.lore",
                List.of("&7Estado actual: %state%", "", "&#FCB75C▶ Clic para cambiar")
        ).stream().map(line -> line.replace("%state%", visLabel)).toList();

        setItem(10, new ItemBuilder(Material.ENDER_EYE)
                .name(player, messages.getRaw(player, "menus.settings.visibility.name", "&#FCB75C&lVisibilidad de Jugadores"))
                .lore(player, visLore)
                .hideFlags()
                .build(), event -> {
            HubPlayer.VisibilityMode nextMode = hubManager.getVisibilityManager().cycleVisibility(player);
            hubManager.getPlayerDataService().save(hubPlayer);
            hubManager.getHotbarManager().updateVisibilityItem(player, nextMode);
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            refresh();
        });

        // 2. Doble Salto (slot 12)
        boolean djEnabled = hubPlayer.isDoubleJumpEnabled();
        String djState = djEnabled
                ? messages.getRaw(player, "menus.settings.double-jump.enabled", "&aActivado")
                : messages.getRaw(player, "menus.settings.double-jump.disabled", "&cDesactivado");
        List<String> djLore = messages.getRawList(
                player,
                "menus.settings.double-jump.lore",
                List.of("&7Estado actual: %state%", "", "&#FCB75C▶ Clic para alternar")
        ).stream().map(line -> line.replace("%state%", djState)).toList();

        setItem(12, new ItemBuilder(Material.RABBIT_FOOT)
                .name(player, messages.getRaw(player, "menus.settings.double-jump.name", "&#FCB75C&lDoble Salto"))
                .lore(player, djLore)
                .glow(djEnabled)
                .hideFlags()
                .build(), event -> {
            boolean next = !hubPlayer.isDoubleJumpEnabled();
            hubPlayer.setDoubleJumpEnabled(next);
            hubManager.getPlayerDataService().save(hubPlayer);
            if (!next && !hubPlayer.isFlying()) {
                player.setAllowFlight(false);
                player.setFlying(false);
            } else if (next
                    && !hubManager.getParkourManager().isInParkour(player)
                    && hubManager.getConfigManager().hasPermission(player, "doublejump-use", Permissions.DOUBLE_JUMP_USE)) {
                player.setAllowFlight(true);
            }
            SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            refresh();
        });

        // 3. Cosméticos (slot 13, solo si el módulo está activo)
        if (hubManager.getCosmeticsManager().isEnabled()) {
            setItem(13, new ItemBuilder(Material.BLAZE_POWDER)
                    .name(player, messages.getRaw(player, "menus.settings.cosmetics.name", "&#FCB75C&lCosméticos"))
                    .lore(player, messages.getRawList(
                            player,
                            "menus.settings.cosmetics.lore",
                            List.of("&7Gestiona tus partículas,", "&7mascotas y sombreros en el Hub.", "", "&#FCB75C▶ Clic para abrir")
                    ))
                    .hideFlags()
                    .build(), event -> {
                SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                hubManager.getMenuManager().openCosmetics(player);
            });
        }

        // 4. Idioma por usuario (slot 14)
        List<String> langLore = messages.getRawList(
                player,
                "menus.settings.language.lore",
                List.of("&7Idioma actual: &f%lang%", "", "&#FCB75C▶ Clic para cambiar")
        ).stream().map(line -> line.replace("%lang%", currentLang)).toList();

        setItem(14, new ItemBuilder(Material.BOOK)
                .name(player, messages.getRaw(player, "menus.settings.language.name", "&#FCB75C&lIdioma"))
                .lore(player, langLore)
                .hideFlags()
                .build(), event -> {
            List<String> available = messages.getAvailableLanguages();
            String current = messages.getEffectiveLanguage(player).toLowerCase(Locale.ROOT);
            int idx = available.indexOf(current);
            String nextLang = available.get((idx + 1) % available.size());
            hubPlayer.setLanguage(nextLang);
            hubManager.getPlayerDataService().save(hubPlayer);
            SoundUtil.play(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);

            String raw = messages.getRaw(player, "language-changed", "%prefix%&aIdioma cambiado a &#FCB75C%lang%&a.")
                    .replace("%prefix%", messages.getPrefix(player))
                    .replace("%lang%", nextLang.toUpperCase(Locale.ROOT));
            player.sendMessage(TextUtil.format(player, raw));
            hubManager.getHotbarManager().giveItems(player);
            new SettingsMenu(player, hubManager).open();
        });

        // 5. Fly (slot 16, si tiene permiso)
        if (hubManager.getConfigManager().hasPermission(player, "command-fly", Permissions.COMMAND_FLY)) {
            boolean flying = player.getAllowFlight() && hubPlayer.isFlying();
            String flyState = flying
                    ? messages.getRaw(player, "menus.settings.fly.enabled", "&aActivado")
                    : messages.getRaw(player, "menus.settings.fly.disabled", "&cDesactivado");
            List<String> flyLore = messages.getRawList(
                    player,
                    "menus.settings.fly.lore",
                    List.of("&7Estado actual: %state%", "", "&#FCB75C▶ Clic para alternar")
            ).stream().map(line -> line.replace("%state%", flyState)).toList();

            setItem(16, new ItemBuilder(Material.FEATHER)
                    .name(player, messages.getRaw(player, "menus.settings.fly.name", "&#FCB75C&lModo Vuelo"))
                    .lore(player, flyLore)
                    .glow(flying)
                    .hideFlags()
                    .build(), event -> {
                boolean next = !hubPlayer.isFlying();
                if (next && hubManager.getParkourManager().isInParkour(player)) {
                    SoundUtil.play(player, Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
                    player.sendMessage(messages.get(player, "parkour-action-blocked", "%prefix%&cNo puedes activar el vuelo durante el parkour."));
                    return;
                }
                hubPlayer.setFlying(next);
                hubManager.getPlayerDataService().save(hubPlayer);
                if (next) {
                    player.setAllowFlight(true);
                    player.setFlying(true);
                } else {
                    player.setFlying(false);
                    boolean keepDoubleJump = hubPlayer.isDoubleJumpEnabled()
                            && hubManager.getConfigManager().isModuleEnabled("double-jump")
                            && !hubManager.getParkourManager().isInParkour(player)
                            && hubManager.getConfigManager().hasPermission(player, "doublejump-use", Permissions.DOUBLE_JUMP_USE);
                    player.setAllowFlight(keepDoubleJump);
                }
                SoundUtil.play(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
                refresh();
            });
        }

        fillEmpty(new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").hideFlags().build());
    }
}
