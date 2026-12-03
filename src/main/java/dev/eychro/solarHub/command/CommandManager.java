package dev.eychro.solarHub.command;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.command.admin.BuildModeCommand;
import dev.eychro.solarHub.command.admin.FlyCommand;
import dev.eychro.solarHub.command.admin.SetSpawnCommand;
import dev.eychro.solarHub.command.admin.SolarHubCommand;
import dev.eychro.solarHub.command.user.CosmeticsCommand;
import dev.eychro.solarHub.command.user.HubCommand;
import dev.eychro.solarHub.command.user.PetCommand;
import dev.eychro.solarHub.command.user.ProfileCommand;
import dev.eychro.solarHub.command.user.QueueCommand;
import dev.eychro.solarHub.command.user.SocialCommand;
import dev.eychro.solarHub.command.user.SpawnCommand;
import dev.eychro.solarHub.core.HubManager;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;

public class CommandManager {

    private final SolarHub plugin;
    private final HubManager hubManager;

    public CommandManager(SolarHub plugin, HubManager hubManager) {
        this.plugin = plugin;
        this.hubManager = hubManager;
    }

    public void registerAll() {
        register("solarhub", new SolarHubCommand(hubManager));
        register("setspawn", new SetSpawnCommand(hubManager));
        register("spawn", new SpawnCommand(hubManager));
        register("hub", new HubCommand(hubManager));
        register("build", new BuildModeCommand(hubManager));
        register("fly", new FlyCommand(hubManager));
        register("discord", new SocialCommand(hubManager, "discord"));
        register("website", new SocialCommand(hubManager, "website"));
        register("store", new SocialCommand(hubManager, "store"));
        register("profile", new ProfileCommand(hubManager));
        register("cosmetics", new CosmeticsCommand(hubManager));
        register("pet", new PetCommand(hubManager));
        register("queue", new QueueCommand(hubManager, false));
        register("leavequeue", new QueueCommand(hubManager, true));
    }

    private void register(String name, CommandExecutor executor) {
        PluginCommand command = plugin.getCommand(name);
        if (command == null) {
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }
}
