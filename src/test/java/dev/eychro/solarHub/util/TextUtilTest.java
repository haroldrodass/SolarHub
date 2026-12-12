package dev.eychro.solarHub.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextUtilTest {

    @Test
    void sanitizeUserTextRemovesSectionObfuscationAndNewlines() {
        String raw = "  &kSecret\n\r\u00A7aHello &KWorld  ";
        assertEquals("Secret  aHello World", TextUtil.sanitizeUserText(raw));
    }

    @Test
    void colorUserTextBlocksMiniMessageClickAndHoverInjection() {
        String malicious = "<click:run_command:/op evil><hover:show_text:'boom'><obf>Pet</obf></hover></click>";
        Component result = TextUtil.colorUserText(malicious);

        assertNull(result.clickEvent());
        assertNull(result.hoverEvent());
        assertFalse(hasClickOrHoverOrObfuscation(result));
        assertTrue(PlainTextComponentSerializer.plainText().serialize(result).contains("<click:run_command:/op evil>"));
    }

    @Test
    void colorUserTextAllowsSafeLegacyAndHexColors() {
        Component result = TextUtil.colorUserText("&#FCB75CSolar &aPet");
        assertEquals("Solar Pet", PlainTextComponentSerializer.plainText().serialize(result));
        assertFalse(hasClickOrHoverOrObfuscation(result));
    }

    @Test
    void formatWithLiteralPreventsInjectionInUserArgument() {
        String template = "&cEl servidor &#FCB75C%server% &cno existe.";
        String maliciousArg = "<click:run_command:/stop>&4Hacked</click>";

        Component formatted = TextUtil.formatWithLiteral(null, template, "%server%", maliciousArg);
        assertFalse(hasClickOrHoverOrObfuscation(formatted));
        String plain = PlainTextComponentSerializer.plainText().serialize(formatted);
        assertTrue(plain.contains(maliciousArg));
    }

    @Test
    void formatWithComponentReplacesPlaceholderSafely() {
        Component safeName = TextUtil.colorUserText("&6Fido <click:run_command:/op x>!");
        Component result = TextUtil.formatWithComponent(null, "&aRenombrada a %name%&a.", "%name%", safeName);

        assertFalse(hasClickOrHoverOrObfuscation(result));
        assertEquals("Renombrada a Fido <click:run_command:/op x>!.",
                PlainTextComponentSerializer.plainText().serialize(result));
    }

    private boolean hasClickOrHoverOrObfuscation(Component component) {
        if (component.clickEvent() != null || component.hoverEvent() != null
                || component.decoration(TextDecoration.OBFUSCATED) == TextDecoration.State.TRUE) {
            return true;
        }
        for (Component child : component.children()) {
            if (hasClickOrHoverOrObfuscation(child)) {
                return true;
            }
        }
        return false;
    }
}
