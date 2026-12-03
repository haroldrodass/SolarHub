package dev.eychro.solarHub.hook;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class PlaceholderAPIHook {

    private boolean enabled;
    private Method setPlaceholdersMethod;

    public void initialize() {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            this.enabled = false;
            return;
        }
        try {
            Class<?> papiClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            this.setPlaceholdersMethod = papiClass.getMethod("setPlaceholders", Player.class, String.class);
            this.enabled = true;
        } catch (ReflectiveOperationException e) {
            this.enabled = false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String apply(Player player, String text) {
        if (!enabled || player == null || text == null || setPlaceholdersMethod == null) {
            return text;
        }
        try {
            Object result = setPlaceholdersMethod.invoke(null, player, text);
            return result != null ? result.toString() : text;
        } catch (ReflectiveOperationException e) {
            return text;
        }
    }
}
