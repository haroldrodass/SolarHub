package dev.eychro.solarHub.core;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ModuleManager {

    private final Map<String, Module> modules = new LinkedHashMap<>();

    public void register(Module module) {
        modules.put(module.getName().toLowerCase(), module);
    }

    public void enableAll() {
        for (Module module : modules.values()) {
            module.enable();
        }
    }

    public void disableAll() {
        for (Module module : modules.values()) {
            module.disable();
        }
    }

    public void reloadAll() {
        for (Module module : modules.values()) {
            module.reload();
        }
    }

    public Module getModule(String name) {
        return modules.get(name.toLowerCase());
    }

    public <T extends Module> T getModule(String name, Class<T> type) {
        Module module = getModule(name);
        if (type.isInstance(module)) {
            return type.cast(module);
        }
        return null;
    }

    public Collection<Module> getModules() {
        return Collections.unmodifiableCollection(modules.values());
    }
}
