package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;

import java.awt.Color;


public class ConfigurationSlashCommand {

    private final DrakenseDiscordBotPlugin plugin;

    public ConfigurationSlashCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
    }


    public void executeSetRole(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden usar este comando").setEphemeral(true).queue();
            return;
        }

        String modalidad = event.getOption("modalidad", OptionMapping::getAsString);
        String tier = event.getOption("tier", OptionMapping::getAsString);
        Role role = event.getOption("rol", OptionMapping::getAsRole);

        if (modalidad == null || tier == null || role == null) {
            event.reply("Faltan parámetros").setEphemeral(true).queue();
            return;
        }

        String modalityKey = modalidad.toLowerCase().replace("pvp", "");
        String tierKey = tier.toLowerCase();
        String configPath = "roles.tiers." + modalityKey + "." + tierKey;

        plugin.getConfig().set(configPath, role.getIdLong());
        plugin.saveConfig();

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Configuración Actualizada");
        embed.setDescription(String.format(
                "**Modalidad:** %s\n**Tier:** %s\n**Rol:** %s\n\n✓ Configuración guardada correctamente",
                modalidad, tier.toUpperCase(), role.getAsMention()
        ));
        embed.setColor(Color.GREEN);
        embed.setFooter("Configurado por " + event.getUser().getName(), event.getUser().getAvatarUrl());

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();

        plugin.getLogger().info(String.format(
                "Rol configurado: %s %s -> %s (por %s)",
                modalidad, tier.toUpperCase(), role.getName(), event.getUser().getName()
        ));
    }


    public void executeShowConfig(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden ver la configuración").setEphemeral(true).queue();
            return;
        }

        event.deferReply(true).queue();

        Guild guild = event.getGuild();
        if (guild == null) {
            event.getHook().sendMessage("Error: No se pudo obtener el servidor").setEphemeral(true).queue();
            return;
        }

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Configuración de Roles");
        embed.setColor(Color.BLUE);

        String[] modalities = {"nethpot", "sword", "crystalpvp", "macepvp"};
        String[] tiers = {"ht1", "ht2", "ht3", "ht4", "ht5", "lt1", "lt2", "lt3", "lt4", "lt5"};

        for (String mod : modalities) {
            StringBuilder value = new StringBuilder();
            boolean hasRoles = false;

            for (String tier : tiers) {
                long roleId = plugin.getConfig().getLong("roles.tiers." + mod + "." + tier, 0L);
                if (roleId != 0) {
                    Role role = guild.getRoleById(roleId);
                    if (role != null) {
                        value.append(String.format("`%s` → %s\n", tier.toUpperCase(), role.getAsMention()));
                        hasRoles = true;
                    } else {
                        value.append(String.format("`%s` → Rol no encontrado (ID: %d)\n", tier.toUpperCase(), roleId));
                        hasRoles = true;
                    }
                }
            }

            if (hasRoles) {
                embed.addField(capitalizeFirst(mod), value.toString(), false);
            } else {
                embed.addField(capitalizeFirst(mod), "_Sin roles configurados_", false);
            }
        }

        long resultsChannel = plugin.getConfig().getLong("discord.results_channel_id", 0L);
        long cheaterlistChannel = plugin.getConfig().getLong("discord.cheaterlist_channel_id", 0L);

        String channelInfo = String.format(
                "Results: %s\nCheaterlist: %s",
                resultsChannel != 0 ? "<#" + resultsChannel + ">" : "No configurado",
                cheaterlistChannel != 0 ? "<#" + cheaterlistChannel + ">" : "No configurado"
        );
        embed.addField("Canales", channelInfo, false);

        embed.setFooter("Usa /configuracion para cambiar roles", guild.getIconUrl());

        event.getHook().sendMessageEmbeds(embed.build()).setEphemeral(true).queue();
    }


    public void executeSetChannel(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden configurar canales").setEphemeral(true).queue();
            return;
        }

        String tipo = event.getOption("tipo", OptionMapping::getAsString);
        String channelMention = event.getOption("canal", OptionMapping::getAsString);

        if (tipo == null || channelMention == null) {
            event.reply("Faltan parámetros. Uso: `/set_canal tipo:results canal:#canal`").setEphemeral(true).queue();
            return;
        }

        if (!tipo.equals("results") && !tipo.equals("cheaterlist")) {
            event.reply("Tipo inválido. Usa: `results` o `cheaterlist`").setEphemeral(true).queue();
            return;
        }

        long channelId;
        try {
            channelId = Long.parseLong(channelMention.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            event.reply("Canal inválido").setEphemeral(true).queue();
            return;
        }

        if (event.getGuild() != null && event.getGuild().getTextChannelById(channelId) == null) {
            event.reply("Advertencia: El canal especificado no existe o el bot no tiene acceso").setEphemeral(true).queue();
        }

        String configKey = tipo.equals("results") ? "discord.results_channel_id" : "discord.cheaterlist_channel_id";
        plugin.getConfig().set(configKey, channelId);
        plugin.saveConfig();

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Canal Configurado");
        embed.setDescription(String.format("Canal de **%s** configurado: <#%d>", tipo, channelId));
        embed.setColor(Color.GREEN);

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();

        plugin.getLogger().info(String.format(
                "Canal configurado: %s -> %d (por %s)",
                tipo, channelId, event.getUser().getName()
        ));
    }


    private boolean isAdmin(SlashCommandInteractionEvent event) {
        Member member = event.getMember();
        return member != null && member.hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR);
    }


    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}