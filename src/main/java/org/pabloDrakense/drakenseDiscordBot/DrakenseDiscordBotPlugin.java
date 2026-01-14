package org.pabloDrakense.drakenseDiscordBot;

import org.pabloDrakense.drakenseDiscordBot.Discord.commands.AutoRestartCommand;
import org.pabloDrakense.drakenseDiscordBot.Discord.commands.BroadcastCommand;
import org.pabloDrakense.drakenseDiscordBot.config.ConfigManager;
import org.pabloDrakense.drakenseDiscordBot.Discord.DiscordBot;
import org.pabloDrakense.drakenseDiscordBot.managers.*;
import net.luckperms.api.LuckPerms;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;


public class DrakenseDiscordBotPlugin extends JavaPlugin {

    private static DrakenseDiscordBotPlugin instance;
    private ConfigManager configManager;
    private DiscordBot discordBot;
    private TagManager tagManager;
    private BanlistManager banlistManager;
    private CheaterlistManager cheaterlistManager;
    private LuckPerms luckPerms;
    private PermissionManager permissionManager;
    private ReloadManager reloadManager;
    private AutoRestartManager autoRestartManager;
    private GuildManager guildManager;
    private TesterStatsManager testerStatsManager;
    private BackendManager backendManager;


    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        configManager = new ConfigManager(this);

        if (!setupLuckPerms()) {
            getLogger().severe("┌────────────────────────────────────");
            getLogger().severe("  LuckPerms no encontrado");
            getLogger().severe("└────────────────────────────────────");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        tagManager = new TagManager(this);
        banlistManager = new BanlistManager(this);
        cheaterlistManager = new CheaterlistManager(this);
        permissionManager = new PermissionManager(this);
        reloadManager = new ReloadManager(this);
        autoRestartManager = new AutoRestartManager(this);
        guildManager = new GuildManager(this);
        testerStatsManager = new TesterStatsManager(this);
        backendManager = new BackendManager(this);

        registerBukkitCommands();

        String token = getConfig().getString("discord.token");
        if (token != null && !token.isEmpty() && !token.equals("YOUR_BOT_TOKEN_HERE")) {
            try {
                discordBot = new DiscordBot(this);
                discordBot.start();

                getLogger().info("┌────────────────────────────────────");
                getLogger().info("  Drakense Discord Bot v1.0.0");
                getLogger().info("   LuckPerms: Conectado");
                getLogger().info("└────────────────────────────────────");


            } catch (Exception e) {
                getLogger().log(Level.SEVERE, "┌────────────────────────────────────");
                getLogger().log(Level.SEVERE, "  Error al iniciar bot de Discord");
                getLogger().log(Level.SEVERE, "  Revisa el token en config.yml");
                getLogger().log(Level.SEVERE, "└────────────────────────────────────", e);
            }
        } else {
            getLogger().warning("┌────────────────────────────────────");
            getLogger().warning("  Token de Discord no configurado");
            getLogger().warning("└────────────────────────────────────");
        }

        if (autoRestartManager.isEnabled()) {
            autoRestartManager.start();
        }
    }

    @Override
    public void onDisable() {

        if (autoRestartManager != null) {
            autoRestartManager.stop();
        }

        if (discordBot != null) {
            getLogger().info("Cerrando bot de Discord...");
            discordBot.shutdown();
        }

        getLogger().info("Drakense Discord Bot deshabilitado");
    }

    private boolean setupLuckPerms() {
        RegisteredServiceProvider<LuckPerms> provider =
                Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (provider != null) {
            luckPerms = provider.getProvider();
            return true;
        }
        return false;
    }

    private void registerBukkitCommands() {
        getCommand("autoRestart").setExecutor(new AutoRestartCommand(this));

        getCommand("pabloBroadcast").setExecutor(new BroadcastCommand());

        getLogger().info("Comandos de Bukkit registrados");
    }



    public static DrakenseDiscordBotPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DiscordBot getDiscordBot() {
        return discordBot;
    }

    public TagManager getTagManager() {
        return tagManager;
    }

    public BanlistManager getBanlistManager() {
        return banlistManager;
    }

    public CheaterlistManager getCheaterlistManager() {
        return cheaterlistManager;
    }



    public LuckPerms getLuckPerms() {
        return luckPerms;
    }

    public PermissionManager getPermissionManager() {return permissionManager;}

    public ReloadManager getReloadManager() {return reloadManager;}

    public AutoRestartManager getAutoRestartManager() {return autoRestartManager;}

    public GuildManager getGuildManager() {return guildManager;}

    public TesterStatsManager getTesterStatsManager() {return testerStatsManager;}

    public BackendManager getBackendManager() {return backendManager;}
}