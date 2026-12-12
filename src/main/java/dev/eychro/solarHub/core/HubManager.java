package dev.eychro.solarHub.core;

import dev.eychro.solarHub.SolarHub;
import dev.eychro.solarHub.command.CommandManager;
import dev.eychro.solarHub.config.ConfigManager;
import dev.eychro.solarHub.config.MenusConfig;
import dev.eychro.solarHub.config.MessagesManager;
import dev.eychro.solarHub.config.ScoreboardConfig;
import dev.eychro.solarHub.gui.MenuManager;
import dev.eychro.solarHub.hook.HookManager;
import dev.eychro.solarHub.listener.ListenerManager;
import dev.eychro.solarHub.module.announcement.AnnouncementManager;
import dev.eychro.solarHub.module.cosmetics.CosmeticsManager;
import dev.eychro.solarHub.module.hologram.HologramManager;
import dev.eychro.solarHub.module.hotbar.HotbarManager;
import dev.eychro.solarHub.module.moderation.ModerationManager;
import dev.eychro.solarHub.module.npc.NpcManager;
import dev.eychro.solarHub.module.parkour.ParkourManager;
import dev.eychro.solarHub.module.queue.QueueManager;
import dev.eychro.solarHub.module.scoreboard.ScoreboardManager;
import dev.eychro.solarHub.module.spawn.SpawnManager;
import dev.eychro.solarHub.module.tablist.TablistManager;
import dev.eychro.solarHub.module.visibility.VisibilityManager;
import dev.eychro.solarHub.service.PlayerDataService;
import dev.eychro.solarHub.service.ProxyService;
import dev.eychro.solarHub.service.SqlStorageService;
import dev.eychro.solarHub.service.StorageService;
import dev.eychro.solarHub.service.YamlStorageService;
import dev.eychro.solarHub.util.TaskUtil;
import dev.eychro.solarHub.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.scheduler.BukkitTask;

public class HubManager {

    private final SolarHub plugin;

    private ConfigManager configManager;
    private MessagesManager messagesManager;
    private ScoreboardConfig scoreboardConfig;
    private MenusConfig menusConfig;

    private StorageService storageService;
    private PlayerDataService playerDataService;
    private ProxyService proxyService;
    private HookManager hookManager;

    private ModuleManager moduleManager;
    private SpawnManager spawnManager;
    private ScoreboardManager scoreboardManager;
    private TablistManager tablistManager;
    private HotbarManager hotbarManager;
    private VisibilityManager visibilityManager;
    private AnnouncementManager announcementManager;
    private CosmeticsManager cosmeticsManager;
    private ParkourManager parkourManager;
    private QueueManager queueManager;
    private NpcManager npcManager;
    private HologramManager hologramManager;
    private ModerationManager moderationManager;
    private MenuManager menuManager;

    private ListenerManager listenerManager;
    private CommandManager commandManager;
    private BukkitTask proxySyncTask;

    public HubManager(SolarHub plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        this.configManager = new ConfigManager(plugin);
        this.storageService = createStorageService();
        this.playerDataService = new PlayerDataService(storageService);
        this.messagesManager = new MessagesManager(plugin, configManager, playerDataService);
        this.scoreboardConfig = new ScoreboardConfig(plugin);
        this.menusConfig = new MenusConfig(plugin);

        this.proxyService = new ProxyService(plugin);
        TextUtil.setConfigManager(configManager);
        TextUtil.setProxyService(proxyService);
        this.hookManager = new HookManager(plugin);
        this.hookManager.initialize();
        TextUtil.setHookManager(hookManager);
        this.proxySyncTask = TaskUtil.runTimer(plugin, proxyService::requestNetworkCount, 40L, 100L);

        this.moduleManager = new ModuleManager();
        this.spawnManager = new SpawnManager(configManager);
        this.scoreboardManager = new ScoreboardManager(plugin, configManager, scoreboardConfig);
        this.tablistManager = new TablistManager(plugin, configManager, scoreboardConfig);
        this.hotbarManager = new HotbarManager(plugin, configManager, menusConfig, messagesManager, playerDataService);
        this.visibilityManager = new VisibilityManager(plugin, configManager, playerDataService);
        this.announcementManager = new AnnouncementManager(plugin, configManager, messagesManager);
        this.cosmeticsManager = new CosmeticsManager(plugin, configManager);
        this.visibilityManager.setCosmeticsManager(cosmeticsManager);
        this.parkourManager = new ParkourManager(plugin, configManager, storageService);
        this.queueManager = new QueueManager(plugin, configManager, menusConfig, messagesManager, proxyService);
        this.npcManager = new NpcManager(plugin, configManager, hookManager);
        this.hologramManager = new HologramManager(configManager, hookManager);
        this.moderationManager = new ModerationManager(configManager, messagesManager);

        this.moduleManager.register(spawnManager);
        this.moduleManager.register(scoreboardManager);
        this.moduleManager.register(tablistManager);
        this.moduleManager.register(hotbarManager);
        this.moduleManager.register(visibilityManager);
        this.moduleManager.register(announcementManager);
        this.moduleManager.register(cosmeticsManager);
        this.moduleManager.register(parkourManager);
        this.moduleManager.register(queueManager);
        this.moduleManager.register(npcManager);
        this.moduleManager.register(hologramManager);
        this.moduleManager.register(moderationManager);
        this.moduleManager.enableAll();

        this.hookManager.registerPlaceholderExpansion(this);

        this.menuManager = new MenuManager(this);

        this.listenerManager = new ListenerManager(plugin, this);
        this.listenerManager.registerAll();

        this.commandManager = new CommandManager(plugin, this);
        this.commandManager.registerAll();

        printStartupBanner();
    }

    private void printStartupBanner() {
        ConsoleCommandSender console = Bukkit.getConsoleSender();
        String version = plugin.getPluginMeta().getVersion();
        String language = configManager.getLanguage();
        String papiStatus = hookManager.getPlaceholderAPIHook().isEnabled() ? "&aActivo" : "&cInactivo";
        String lpStatus = hookManager.getLuckPermsHook().isEnabled() ? "&aActivo" : "&cInactivo";
        String dhStatus = hookManager.isDecentHologramsEnabled() ? "&aActivo" : "&eNo instalado (Recomendado)";
        String fnStatus = hookManager.isFancyNpcsEnabled() ? "&aActivo" : "&eNo instalado (Recomendado)";

        console.sendMessage(TextUtil.color("&#FCB75C#####################################"));
        console.sendMessage(TextUtil.color(""));
        console.sendMessage(TextUtil.color("              " + TextUtil.BRAND));
        console.sendMessage(TextUtil.color(""));
        console.sendMessage(TextUtil.color("&#FCB75C#####################################"));
        console.sendMessage(TextUtil.color("&7enabled: &atrue"));
        console.sendMessage(TextUtil.color("&7version: &#FCB75C" + version));
        console.sendMessage(TextUtil.color("&7language: &#FCB75C" + language + " &8(&f" + String.join(", ", messagesManager.getAvailableLanguages()) + "&8)"));
        console.sendMessage(TextUtil.color("&7modules: &#FCB75C" + moduleManager.getModules().size()));
        console.sendMessage(TextUtil.color("&7hooks: &fPlaceholderAPI " + papiStatus + " &8| &fLuckPerms " + lpStatus));
        console.sendMessage(TextUtil.color("&7addons: &fDecentHolograms " + dhStatus + " &8| &fFancyNpcs " + fnStatus));
        console.sendMessage(TextUtil.color("&#FCB75C#####################################"));
    }

    public void shutdown() {
        if (proxySyncTask != null) {
            proxySyncTask.cancel();
            proxySyncTask = null;
        }
        if (menuManager != null) {
            menuManager.closeAllMenus();
        }
        if (moduleManager != null) {
            moduleManager.disableAll();
        }
        if (hookManager != null) {
            hookManager.shutdown();
        }
        TextUtil.setConfigManager(null);
        TextUtil.setProxyService(null);
        TextUtil.setHookManager(null);
        if (proxyService != null) {
            proxyService.shutdown();
        }
        if (playerDataService != null) {
            playerDataService.clear();
        }
        if (storageService != null) {
            storageService.shutdown();
        }
    }

    public void reload() {
        if (menuManager != null) {
            menuManager.closeAllMenus();
        }
        configManager.reload();
        messagesManager.reload();
        scoreboardConfig.reload();
        menusConfig.reload();
        moduleManager.reloadAll();
        for (org.bukkit.entity.Player player : Bukkit.getOnlinePlayers()) {
            dev.eychro.solarHub.model.HubPlayer hubPlayer = playerDataService.get(player.getUniqueId());
            if (hubPlayer != null) {
                cosmeticsManager.restorePlayer(player, hubPlayer, messagesManager);
            }
        }
    }

    public SolarHub getPlugin() {
        return plugin;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MessagesManager getMessagesManager() {
        return messagesManager;
    }

    public ScoreboardConfig getScoreboardConfig() {
        return scoreboardConfig;
    }

    public MenusConfig getMenusConfig() {
        return menusConfig;
    }

    public PlayerDataService getPlayerDataService() {
        return playerDataService;
    }

    public ProxyService getProxyService() {
        return proxyService;
    }

    public HookManager getHookManager() {
        return hookManager;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public SpawnManager getSpawnManager() {
        return spawnManager;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public TablistManager getTablistManager() {
        return tablistManager;
    }

    public HotbarManager getHotbarManager() {
        return hotbarManager;
    }

    public VisibilityManager getVisibilityManager() {
        return visibilityManager;
    }

    public AnnouncementManager getAnnouncementManager() {
        return announcementManager;
    }

    public CosmeticsManager getCosmeticsManager() {
        return cosmeticsManager;
    }

    public ParkourManager getParkourManager() {
        return parkourManager;
    }

    public QueueManager getQueueManager() {
        return queueManager;
    }

    public NpcManager getNpcManager() {
        return npcManager;
    }

    public HologramManager getHologramManager() {
        return hologramManager;
    }

    public ModerationManager getModerationManager() {
        return moderationManager;
    }

    public MenuManager getMenuManager() {
        return menuManager;
    }

    private StorageService createStorageService() {
        String type = configManager.getConfig().getString("storage.type", "YAML");
        if (type != null && (type.equalsIgnoreCase("SQLITE") || type.equalsIgnoreCase("MYSQL"))) {
            boolean isMysql = type.equalsIgnoreCase("MYSQL");
            try {
                SqlStorageService sql = new SqlStorageService(plugin, configManager, isMysql);
                sql.initialize();
                return sql;
            } catch (Exception e) {
                plugin.getLogger().warning("No se pudo conectar a " + type + ", usando YAML como respaldo: " + e.getMessage());
            }
        }
        YamlStorageService yaml = new YamlStorageService(plugin);
        yaml.initialize();
        return yaml;
    }
}
