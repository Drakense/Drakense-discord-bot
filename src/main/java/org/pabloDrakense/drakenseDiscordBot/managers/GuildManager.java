package org.pabloDrakense.drakenseDiscordBot.managers;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.bukkit.configuration.file.FileConfiguration;

public class GuildManager {

    private final DrakenseDiscordBotPlugin plugin;
    private long configuredGuildId;

    public GuildManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        loadGuildId();
    }

    private void loadGuildId() {
        FileConfiguration config = plugin.getConfig();
        this.configuredGuildId = config.getLong("discord.guild_id", 0L);

        if (configuredGuildId != 0) {
            plugin.getLogger().info("Guild configurado: " + configuredGuildId);
        } else {
            plugin.getLogger().warning("Guild no configurado. Usa /set_guild");
        }
    }

    public void setGuildId(long guildId) {
        this.configuredGuildId = guildId;
        plugin.getConfig().set("discord.guild_id", guildId);
        plugin.saveConfig();
        plugin.getLogger().info("Guild ID guardado: " + guildId);
    }

    public long getGuildId() {
        return configuredGuildId;
    }

    public boolean isConfigured() {
        return configuredGuildId != 0;
    }
}