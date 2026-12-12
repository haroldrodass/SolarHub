package dev.eychro.solarHub.util;

import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.hook.HookManager;
import dev.eychro.solarHub.service.ProxyService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextUtil {

    public static final String BRAND = "&#FCB75CS&#FDC377o&#FDCF92l&#FEDBAEa&#FEE7C9r&#FFF3E4H&#FFFFFFub";

    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final Pattern MINI_TAG_PATTERN = Pattern.compile("<[a-zA-Z/#][^>]*>");
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern OBFUSCATED_CODE_PATTERN = Pattern.compile("(?i)[&\u00A7]k");
    private static final Pattern SECTION_SIGN_PATTERN = Pattern.compile("\u00A7");

    private static volatile ConfigManager configManager;
    private static volatile ProxyService proxyService;
    private static volatile HookManager hookManager;

    private TextUtil() {
    }

    public static void setConfigManager(ConfigManager config) {
        configManager = config;
    }

    public static void setProxyService(ProxyService service) {
        proxyService = service;
    }

    public static void setHookManager(HookManager hooks) {
        hookManager = hooks;
    }

    public static Component color(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        if (MINI_TAG_PATTERN.matcher(text).find()) {
            String converted = legacyToMiniMessage(text);
            return MINI_MESSAGE.deserialize(converted);
        }
        return LEGACY_SERIALIZER.deserialize(text);
    }

    private static String legacyToMiniMessage(String input) {
        String result = HEX_PATTERN.matcher(input).replaceAll("<#$1>");
        if (result.indexOf('&') < 0 && result.indexOf('\u00A7') < 0) {
            return result;
        }
        StringBuilder sb = new StringBuilder(result.length() + 16);
        for (int i = 0; i < result.length(); i++) {
            char c = result.charAt(i);
            if ((c == '&' || c == '\u00A7') && i + 1 < result.length()) {
                String tag = mapLegacyCode(Character.toLowerCase(result.charAt(i + 1)));
                if (tag != null) {
                    sb.append(tag);
                    i++;
                    continue;
                }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String mapLegacyCode(char code) {
        return switch (code) {
            case '0' -> "<black>";
            case '1' -> "<dark_blue>";
            case '2' -> "<dark_green>";
            case '3' -> "<dark_aqua>";
            case '4' -> "<dark_red>";
            case '5' -> "<dark_purple>";
            case '6' -> "<gold>";
            case '7' -> "<gray>";
            case '8' -> "<dark_gray>";
            case '9' -> "<blue>";
            case 'a' -> "<green>";
            case 'b' -> "<aqua>";
            case 'c' -> "<red>";
            case 'd' -> "<light_purple>";
            case 'e' -> "<yellow>";
            case 'f' -> "<white>";
            case 'k' -> "<obfuscated>";
            case 'l' -> "<bold>";
            case 'm' -> "<strikethrough>";
            case 'n' -> "<underlined>";
            case 'o' -> "<italic>";
            case 'r' -> "<reset>";
            default -> null;
        };
    }

    public static String replacePlaceholders(Player player, String text) {
        if (text == null) {
            return "";
        }
        String result = text;
        if (result.contains("%brand%")) {
            ConfigManager cfg = configManager;
            String brand = cfg != null ? cfg.getBrand() : BRAND;
            result = result.replace("%brand%", brand);
        }
        if (result.contains("%online%")) {
            result = result.replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()));
        }
        if (result.contains("%network_online%")) {
            ProxyService proxy = proxyService;
            int networkOnline = proxy != null ? proxy.getNetworkOnline() : Bukkit.getOnlinePlayers().size();
            result = result.replace("%network_online%", String.valueOf(networkOnline));
        }
        if (result.contains("%max_players%")) {
            result = result.replace("%max_players%", String.valueOf(Bukkit.getMaxPlayers()));
        }

        if (player != null) {
            if (result.contains("%player%")) {
                result = result.replace("%player%", player.getName());
            }
            if (result.contains("%displayname%")) {
                String displayName = PlainTextComponentSerializer.plainText().serialize(player.displayName());
                result = result.replace("%displayname%", displayName);
            }
            if (result.contains("%ping%")) {
                result = result.replace("%ping%", String.valueOf(player.getPing()));
            }
            if (result.contains("%world%")) {
                result = result.replace("%world%", player.getWorld().getName());
            }

            HookManager hooks = hookManager;
            if (hooks != null && result.contains("%lp_")) {
                result = result
                        .replace("%lp_prefix%", hooks.getLuckPermsHook().getPrefix(player))
                        .replace("%lp_suffix%", hooks.getLuckPermsHook().getSuffix(player))
                        .replace("%lp_group%", hooks.getLuckPermsHook().getPrimaryGroup(player));
            }

            if (hooks != null && hooks.getPlaceholderAPIHook().isEnabled() && result.indexOf('%') >= 0 && Bukkit.isPrimaryThread()) {
                result = hooks.getPlaceholderAPIHook().apply(player, result);
            }
        }
        return result;
    }

    public static Component format(Player player, String text) {
        return color(replacePlaceholders(player, text));
    }

    /**
     * Formatea una plantilla sustituyendo un placeholder por texto literal del usuario,
     * evitando inyección de etiquetas MiniMessage, códigos legacy y placeholders de PAPI.
     */
    public static Component formatWithLiteral(Player player, String template, String placeholder, String literalValue) {
        String safeLiteral = literalValue == null ? "" : literalValue;
        return formatWithComponent(player, template, placeholder, Component.text(safeLiteral));
    }

    /**
     * Formatea una plantilla sustituyendo un placeholder por un Component ya construido de forma segura.
     */
    public static Component formatWithComponent(Player player, String template, String placeholder, Component replacement) {
        Component base = format(player, template);
        if (placeholder == null || placeholder.isEmpty()) {
            return base;
        }
        Component safeReplacement = replacement == null ? Component.empty() : replacement;
        return base.replaceText(builder -> builder.matchLiteral(placeholder).replacement(safeReplacement));
    }

    /**
     * Colorea nombres definidos por el usuario (ej. mascotas) permitiendo solo códigos legacy (& y &#RRGGBB),
     * bloqueando &k (ofuscado), etiquetas MiniMessage (<click>, <hover>, etc.) y placeholders PAPI.
     */
    public static Component colorUserText(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        String sanitized = sanitizeUserText(text);
        return LEGACY_SERIALIZER.deserialize(sanitized);
    }

    public static String sanitizeUserText(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String clean = text.replace('\n', ' ').replace('\r', ' ');
        clean = SECTION_SIGN_PATTERN.matcher(clean).replaceAll("");
        clean = OBFUSCATED_CODE_PATTERN.matcher(clean).replaceAll("");
        return clean.trim();
    }
}
