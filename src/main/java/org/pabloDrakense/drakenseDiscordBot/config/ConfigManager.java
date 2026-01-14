package org.pabloDrakense.drakenseDiscordBot.config;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.bukkit.configuration.file.FileConfiguration;


public class ConfigManager {

    private final DrakenseDiscordBotPlugin plugin;
    private FileConfiguration config;

    public ConfigManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
    }


    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
        plugin.getLogger().info("✓ Configuración recargada");
    }



    public String getDiscordToken() {
        return config.getString("discord.token", "");
    }

    public long getGuildId() {
        return config.getLong("discord.guild_id", 0L);
    }

    public long getResultsChannelId() {
        return config.getLong("discord.results_channel_id", 1409308425577562172L);
    }

    public long getCheaterlistChannelId() {
        return config.getLong("discord.cheaterlist_channel_id", 1409723977869299792L);
    }

    public String getCheaterRoleName() {
        return config.getString("discord.cheater_role_name", "Hacking Subhuman");
    }



    public boolean shouldRemoveOldTags() {
        return config.getBoolean("tags.remove_old_tags", true);
    }

    public boolean shouldNotifyPlayer() {
        return config.getBoolean("tags.notify_player", true);
    }

    public String getTagNotifyMessage() {
        return config.getString("tags.notify_message",
                "\n§8§m━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                        "§6§l  TEST RESULTS\n\n" +
                        "§7Tester: §f%tester%\n" +
                        "§7Modalidad: §e%modality%\n" +
                        "§7Tier: §b%tier%\n\n" +
                        "§a§l✓ §aNuevo tag desbloqueado!\n" +
                        "§7Usa §f/tags §7para equiparlo\n" +
                        "§8§m━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
    }


    public String getBanlistFile() {
        return config.getString("banlist.file", "banlist.json");
    }

    public int getBanlistShowLast() {
        return config.getInt("banlist.show_last", 10);
    }



    public boolean shouldRemoveAllRoles() {
        return config.getBoolean("cheaterlist.remove_all_roles", true);
    }

    public String getCheaterlistNotifyMessage() {
        return config.getString("cheaterlist.notify_message",
                "Has sido añadido a la cheaterlist de Drakense Premium.");
    }



    public boolean isDebugEnabled() {
        return config.getBoolean("debug.enabled", false);
    }

    public boolean shouldLogTags() {
        return config.getBoolean("debug.log_tags", true);
    }

    public boolean shouldLogDiscord() {
        return config.getBoolean("debug.log_discord", true);
    }

    public boolean shouldLogLuckPerms() {
        return config.getBoolean("debug.log_luckperms", true);
    }
}