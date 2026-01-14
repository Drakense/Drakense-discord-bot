package org.pabloDrakense.drakenseDiscordBot.managers;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;

public class CheaterlistManager {

    private final DrakenseDiscordBotPlugin plugin;

    public CheaterlistManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
    }

    public String getCheaterRoleName() {
        return plugin.getConfig().getString("discord.cheater_role_name", "Hacking Subhuman");
    }


    public boolean shouldRemoveAllRoles() {
        return plugin.getConfig().getBoolean("cheaterlist.remove_all_roles", true);
    }


    public String getNotifyMessage() {
        return plugin.getConfig().getString("cheaterlist.notify_message",
                "Has sido añadido a la cheaterlist de Drakense Premium.");
    }
}