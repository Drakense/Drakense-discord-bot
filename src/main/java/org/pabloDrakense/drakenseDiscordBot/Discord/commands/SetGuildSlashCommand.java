package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

public class SetGuildSlashCommand {

    private final DrakenseDiscordBotPlugin plugin;

    public SetGuildSlashCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void execute(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden configurar el guild").setEphemeral(true).queue();
            return;
        }

        Guild guild = event.getGuild();
        if (guild == null) {
            event.reply("Error al obtener el servidor").setEphemeral(true).queue();
            return;
        }

        long guildId = guild.getIdLong();
        plugin.getGuildManager().setGuildId(guildId);

        event.reply(
                "Guild configurado correctamente\n\n" +
                        "Nombre: " + guild.getName() + "\n" +
                        "ID: " + guildId + "\n\n" +
                        "El bot ahora trabajara exclusivamente en este servidor"
        ).setEphemeral(true).queue();

        plugin.getLogger().info("Guild configurado por " + event.getUser().getName() + ": " + guild.getName() + " (" + guildId + ")");
    }

    private boolean isAdmin(SlashCommandInteractionEvent event) {
        Member member = event.getMember();
        return member != null && member.hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR);
    }
}