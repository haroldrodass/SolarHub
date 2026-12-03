package dev.eychro.solarHub.hook;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.UUID;

public class LuckPermsHook {

    private boolean enabled;
    private Object luckPermsApi;
    private Method getUserManagerMethod;
    private Method getUserMethod;
    private Method getCachedDataMethod;
    private Method getMetaDataMethod;
    private Method getPrefixMethod;
    private Method getSuffixMethod;
    private Method getPrimaryGroupMethod;

    public void initialize() {
        if (!Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            this.enabled = false;
            return;
        }
        try {
            Class<?> lpClass = Class.forName("net.luckperms.api.LuckPerms");
            RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(lpClass);
            if (provider == null) {
                this.enabled = false;
                return;
            }
            this.luckPermsApi = provider.getProvider();
            this.getUserManagerMethod = lpClass.getMethod("getUserManager");

            Object userManager = getUserManagerMethod.invoke(luckPermsApi);
            this.getUserMethod = userManager.getClass().getMethod("getUser", UUID.class);

            Class<?> userClass = Class.forName("net.luckperms.api.model.user.User");
            this.getCachedDataMethod = userClass.getMethod("getCachedData");
            this.getPrimaryGroupMethod = userClass.getMethod("getPrimaryGroup");

            Class<?> cachedDataClass = Class.forName("net.luckperms.api.cacheddata.CachedDataManager");
            this.getMetaDataMethod = cachedDataClass.getMethod("getMetaData");

            Class<?> metaDataClass = Class.forName("net.luckperms.api.cacheddata.CachedMetaData");
            this.getPrefixMethod = metaDataClass.getMethod("getPrefix");
            this.getSuffixMethod = metaDataClass.getMethod("getSuffix");

            this.enabled = true;
        } catch (ReflectiveOperationException e) {
            this.enabled = false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getPrefix(Player player) {
        return getMetaString(player, getPrefixMethod);
    }

    public String getSuffix(Player player) {
        return getMetaString(player, getSuffixMethod);
    }

    public String getPrimaryGroup(Player player) {
        if (!enabled || player == null) {
            return "";
        }
        try {
            Object user = getUser(player);
            if (user == null) {
                return "";
            }
            Object group = getPrimaryGroupMethod.invoke(user);
            return group != null ? group.toString() : "";
        } catch (ReflectiveOperationException e) {
            return "";
        }
    }

    private String getMetaString(Player player, Method getter) {
        if (!enabled || player == null || getter == null) {
            return "";
        }
        try {
            Object user = getUser(player);
            if (user == null) {
                return "";
            }
            Object cachedData = getCachedDataMethod.invoke(user);
            Object metaData = getMetaDataMethod.invoke(cachedData);
            Object value = getter.invoke(metaData);
            return value != null ? value.toString() : "";
        } catch (ReflectiveOperationException e) {
            return "";
        }
    }

    private Object getUser(Player player) throws ReflectiveOperationException {
        Object userManager = getUserManagerMethod.invoke(luckPermsApi);
        return getUserMethod.invoke(userManager, player.getUniqueId());
    }
}
