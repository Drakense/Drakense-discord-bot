package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.pabloDrakense.drakenseDiscordBot.managers.TesterStatsManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;

import java.awt.Color;
import java.util.List;

public class StatsSlashCommand {

    private final DrakenseDiscordBotPlugin plugin;
    private final TesterStatsManager statsManager;

    public StatsSlashCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.statsManager = plugin.getTesterStatsManager();
    }

    public void execute(SlashCommandInteractionEvent event) {
        String subcommand = event.getSubcommandName();

        if (subcommand == null) {
            showPersonalStats(event);
            return;
        }

        switch (subcommand) {
            case "personal":
                showPersonalStats(event);
                break;
            case "top":
                showTopTesters(event);
                break;
            case "tester":
                showTesterStats(event);
                break;
            case "reset":
                resetStats(event);
                break;
            default:
                event.reply("Subcomando no reconocido").setEphemeral(true).queue();
        }
    }

    private void showPersonalStats(SlashCommandInteractionEvent event) {
        String userId = event.getUser().getId();
        TesterStatsManager.TesterStats stats = statsManager.getTesterStats(userId);

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Tus estadísticas");
        embed.setColor(Color.BLUE);
        embed.setThumbnail(event.getUser().getAvatarUrl());

        if (stats == null || stats.getCount() == 0) {
            embed.setDescription("Todavia no has realizado ningun test.");
        } else {
            embed.addField("Tests realizados", "**" + stats.getCount() + "**", true);
            embed.addField("Ultimo test", stats.getFormattedLastTest(), true);
        }

        embed.setFooter("Drakense • drakense.top");
        embed.setTimestamp(java.time.Instant.now());

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();
    }

    private void showTopTesters(SlashCommandInteractionEvent event) {
        event.deferReply(false).queue();

        int limit = event.getOption("limit", 10, OptionMapping::getAsInt);
        List<TesterStatsManager.TesterStats> topTesters = statsManager.getTopTesters(limit);

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Top " + limit + " testers");
        embed.setColor(Color.YELLOW);

        if (topTesters.isEmpty()) {
            embed.setDescription("No hay estadísticas disponibles aún.");
        } else {
            StringBuilder description = new StringBuilder();
            int position = 1;

            for (TesterStatsManager.TesterStats stats : topTesters) {
                String medal = "";
                if (position == 1) medal = "🥇 ";
                else if (position == 2) medal = "🥈 ";
                else if (position == 3) medal = "🥉 ";
                else medal = "`" + position + ".` ";

                description.append(medal)
                        .append("**")
                        .append(stats.getName())
                        .append("** - ")
                        .append(stats.getCount())
                        .append(" test")
                        .append(stats.getCount() != 1 ? "s" : "")
                        .append("\n");

                position++;
            }

            embed.setDescription(description.toString());
        }

        embed.setFooter("Drakense • drakense.top");
        embed.setTimestamp(java.time.Instant.now());

        event.getHook().sendMessageEmbeds(embed.build()).queue();
    }

    private void showTesterStats(SlashCommandInteractionEvent event) {
        User targetUser = event.getOption("usuario", OptionMapping::getAsUser);

        if (targetUser == null) {
            event.reply("Debes especificar un usuario").setEphemeral(true).queue();
            return;
        }

        TesterStatsManager.TesterStats stats = statsManager.getTesterStats(targetUser.getId());

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Estadísticas de " + targetUser.getName());
        embed.setColor(Color.CYAN);
        embed.setThumbnail(targetUser.getAvatarUrl());

        if (stats == null || stats.getCount() == 0) {
            embed.setDescription("Este usuario no ha realizado ningún test.");
        } else {
            embed.addField("Tests Realizados", "**" + stats.getCount() + "**", true);
            embed.addField("Ultimo Test", stats.getFormattedLastTest(), true);
        }

        embed.setFooter("Drakense • drakense.top");
        embed.setTimestamp(java.time.Instant.now());

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();
    }

    private void resetStats(SlashCommandInteractionEvent event) {
        if (!event.getMember().hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR)) {
            event.reply("No tienes permisos para usar este comando").setEphemeral(true).queue();
            return;
        }

        User targetUser = event.getOption("usuario", OptionMapping::getAsUser);

        if (targetUser == null) {
            event.reply("Debes especificar un usuario").setEphemeral(true).queue();
            return;
        }

        boolean success = statsManager.resetTester(targetUser.getId());

        if (success) {
            event.reply("Estadísticas de " + targetUser.getAsMention() + " reseteadas correctamente")
                    .setEphemeral(true).queue();
        } else {
            event.reply("El usuario no tiene estadísticas registradas")
                    .setEphemeral(true).queue();
        }
    }
}