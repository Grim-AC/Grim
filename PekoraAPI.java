package acentra.rein.pekora;

import acentra.rein.pekora.api.event.EventBus;
import acentra.rein.pekora.api.plugin.PekoraPlugin;
import acentra.rein.pekora.api.storage.backend.BackendRegistry;
import acentra.rein.pekora.internal.plugin.resolver.PekoraExtensionManager;
import acentra.rein.pekora.internal.event.OptimizedEventBus;
import acentra.rein.pekora.internal.storage.backend.BackendRegistryImpl;
import acentra.rein.pekora.internal.storage.backend.memory.InMemoryBackendProvider;
import acentra.rein.pekora.internal.storage.backend.mongo.MongoBackendProvider;
import acentra.rein.pekora.internal.storage.backend.mysql.MysqlBackendProvider;
import acentra.rein.pekora.internal.storage.backend.postgres.PostgresBackendProvider;
import acentra.rein.pekora.internal.storage.backend.redis.RedisBackendProvider;
import acentra.rein.pekora.internal.storage.backend.sqlite.SqliteBackendProvider;
import acentra.rein.pekora.manager.AlertManagerImpl;
import acentra.rein.pekora.manager.DiscordManager;
import acentra.rein.pekora.manager.InitManager;
import acentra.rein.pekora.manager.SpectateManager;
import acentra.rein.pekora.manager.TickManager;
import acentra.rein.pekora.manager.config.BaseConfigManager;
import acentra.rein.pekora.manager.datastore.DataStoreLifecycle;
import acentra.rein.pekora.manager.init.Initable;
import acentra.rein.pekora.platform.api.Platform;
import acentra.rein.pekora.platform.api.PlatformLoader;
import acentra.rein.pekora.platform.api.PlatformServer;
import acentra.rein.pekora.platform.api.command.CommandService;
import acentra.rein.pekora.platform.api.manager.ItemResetHandler;
import acentra.rein.pekora.platform.api.manager.MessagePlaceHolderManager;
import acentra.rein.pekora.platform.api.manager.PermissionRegistrationManager;
import acentra.rein.pekora.platform.api.manager.PlatformPluginManager;
import acentra.rein.pekora.platform.api.player.PlatformPlayerFactory;
import acentra.rein.pekora.platform.api.scheduler.PlatformScheduler;
import acentra.rein.pekora.platform.api.sender.SenderFactory;
import acentra.rein.pekora.utils.anticheat.PlayerDataManager;
import acentra.rein.pekora.utils.common.arguments.CommonPekoraArguments;
import acentra.rein.pekora.utils.reflection.ReflectionUtils;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

@Getter
public final class PekoraAPI {
    public static final PekoraAPI INSTANCE = new PekoraAPI();

    private final Platform platform = detectPlatform();
    private final BaseConfigManager configManager;
    private final AlertManagerImpl alertManager;
    private final SpectateManager spectateManager;
    private final DiscordManager discordManager;
    private final PlayerDataManager playerDataManager;
    private final TickManager tickManager;
    private final PekoraExtensionManager extensionManager;
    private final EventBus eventBus;
    private final PekoraExternalAPI externalAPI;
    private DataStoreLifecycle dataStoreLifecycle;
    private final BackendRegistry backendRegistry = buildBackendRegistry();
    private PlatformLoader loader;
    private InitManager initManager;
    private boolean initialized = false;

    private PekoraAPI() {
        this.configManager = new BaseConfigManager();
        this.alertManager = new AlertManagerImpl();
        this.spectateManager = new SpectateManager();
        this.discordManager = new DiscordManager();
        this.playerDataManager = new PlayerDataManager();
        this.tickManager = new TickManager();
        this.extensionManager = new PekoraExtensionManager();
        this.eventBus = new OptimizedEventBus(extensionManager);
        this.externalAPI = new PekoraExternalAPI(this);
    }

    private static Platform detectPlatform() {
        Platform override = CommonPekoraArguments.PLATFORM_OVERRIDE.value();
        if (override != null) return override;
        if (ReflectionUtils.hasClass("io.papermc.paper.threadedregions.RegionizedServer")) return Platform.FOLIA;
        if (ReflectionUtils.hasClass("org.bukkit.Bukkit")) return Platform.BUKKIT;
        if (ReflectionUtils.hasClass("net.fabricmc.loader.api.FabricLoader")) return Platform.FABRIC;
        throw new IllegalStateException("Unknown platform!");
    }

    public void load(PlatformLoader platformLoader, Initable... platformSpecificInitables) {
        this.loader = platformLoader;
        this.dataStoreLifecycle = new DataStoreLifecycle(getPekoraPlugin(), backendRegistry);
        this.initManager = new InitManager(loader.getPacketEvents(), platformSpecificInitables);
        this.initManager.load();
        this.initialized = true;
    }

    private static BackendRegistry buildBackendRegistry() {
        BackendRegistryImpl registry = new BackendRegistryImpl();
        registry.register(new SqliteBackendProvider());
        registry.register(new InMemoryBackendProvider());
        registry.register(new MysqlBackendProvider());
        registry.register(new PostgresBackendProvider());
        registry.register(new MongoBackendProvider());
        registry.register(new RedisBackendProvider());
        return registry;
    }

    public void start() {
        checkInitialized();
        initManager.start();
    }

    public void stop() {
        checkInitialized();
        initManager.stop();
    }

    public PlatformScheduler getScheduler() {
        return loader.getScheduler();
    }

    public PlatformPlayerFactory getPlatformPlayerFactory() {
        return loader.getPlatformPlayerFactory();
    }

    public PekoraPlugin getPekoraPlugin() {
        return loader.getPlugin();
    }

    public SenderFactory<?> getSenderFactory() {
        return loader.getSenderFactory();
    }

    public ItemResetHandler getItemResetHandler() {
        return loader.getItemResetHandler();
    }

    public PlatformPluginManager getPluginManager() {
        return loader.getPluginManager();
    }

    public PlatformServer getPlatformServer() {
        return loader.getPlatformServer();
    }

    public @NotNull MessagePlaceHolderManager getMessagePlaceHolderManager() {
        return loader.getMessagePlaceHolderManager();
    }

    public CommandService getCommandService() {
        return loader.getCommandService();
    }

    private void checkInitialized() {
        if (!initialized) {
            throw new IllegalStateException("PekoraAPI has not been initialized!");
        }
    }

    public PermissionRegistrationManager getPermissionManager() {
        return loader.getPermissionManager();
    }
}
