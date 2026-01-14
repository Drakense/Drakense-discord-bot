package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.*;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;


public class CheaterlistSlashCommand {

    private final DrakenseDiscordBotPlugin plugin;

    private static final String[] ALLOWED_ROLES = {
            "│Manager", "│Admin", "│Mod", "│Regulator",
            "│Orientador", "│Helper", "│T-Helper"
    };

    private long cheaterlistChannelId;
    private String cheaterRoleName;

    public CheaterlistSlashCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.cheaterlistChannelId = plugin.getConfig().getLong("discord.cheaterlist_channel_id", 1409723977869299792L);
        this.cheaterRoleName = plugin.getConfig().getString("discord.cheater_role_name", "Hacking Subhuman");
    }

    public void execute(SlashCommandInteractionEvent event) {
        if (!hasPermission(event)) {
            event.reply("No tienes permisos para usar este comando").setEphemeral(true).queue();
            return;
        }

        Guild guild = event.getGuild();
        if (guild == null) {
            event.reply("Este comando solo funciona en servidores").setEphemeral(true).queue();
            return;
        }

        event.deferReply(true).queue();

        User targetUser = event.getOption("usuario", OptionMapping::getAsUser);
        String nombreMC = event.getOption("nombremc", OptionMapping::getAsString);
        String razon = event.getOption("razon", OptionMapping::getAsString);
        String duracion = event.getOption("duracion", OptionMapping::getAsString);

        if (targetUser == null || nombreMC == null || razon == null || duracion == null) {
            event.getHook().sendMessage("Faltan parámetros").setEphemeral(true).queue();
            return;
        }

        Member targetMember = guild.getMember(targetUser);
        if (targetMember == null) {
            event.getHook().sendMessage("Usuario no encontrado en el servidor").setEphemeral(true).queue();
            return;
        }

        if (duracion.trim().equals("0") || duracion.trim().equalsIgnoreCase("0d")) {
            duracion = "Permanente";
        }

        if (plugin.getConfig().getBoolean("cheaterlist.remove_all_roles", true)) {
            List<Role> rolesToRemove = new ArrayList<>(targetMember.getRoles());
            rolesToRemove.removeIf(r -> r.getName().equals("@everyone"));

            for (Role role : rolesToRemove) {
                guild.removeRoleFromMember(targetMember, role).queue(
                        success -> plugin.getLogger().info("Removido rol: " + role.getName()),
                        error -> plugin.getLogger().warning("Error al remover rol: " + error.getMessage())
                );
            }
        }

        Role cheaterRole = guild.getRolesByName(cheaterRoleName, true).stream().findFirst().orElse(null);
        if (cheaterRole != null) {
            guild.addRoleToMember(targetMember, cheaterRole).queue(
                    success -> plugin.getLogger().info("Rol de cheater asignado a " + targetUser.getName()),
                    error -> plugin.getLogger().warning("Error al asignar rol de cheater: " + error.getMessage())
            );
        } else {
            plugin.getLogger().warning("Rol '" + cheaterRoleName + "' no encontrado");
        }

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("CHEATERLIST");
        embed.setDescription(
                "**Usuario:** " + targetUser.getAsMention() + "\n" +
                        "**Nombre MC:** `" + nombreMC + "`\n\n" +
                        "**Razón:**\n> " + razon + "\n\n" +
                        "**Duración:** `" + duracion + "`"
        );
        embed.setColor(Color.RED);
        embed.setThumbnail(targetUser.getAvatarUrl());
        embed.setFooter("Staff DRK | Sistema Anticheat", guild.getIconUrl());

        TextChannel channel = guild.getTextChannelById(cheaterlistChannelId);
        if (channel != null) {
            channel.sendMessageEmbeds(embed.build()).queue(
                    success -> {
                        event.getHook().sendMessage("Usuario agregado a la cheaterlist en " + channel.getAsMention())
                                .setEphemeral(true).queue();
                    },
                    error -> {
                        event.getHook().sendMessage("Error al enviar a cheaterlist: " + error.getMessage())
                                .setEphemeral(true).queue();
                    }
            );
        } else {
            event.getHook().sendMessage("Canal de cheaterlist no configurado").setEphemeral(true).queue();
        }
    }

    private boolean hasPermission(SlashCommandInteractionEvent event) {
        Member member = event.getMember();
        if (member == null) return false;

        if (member.hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR)) {
            return true;
        }

        for (String roleName : ALLOWED_ROLES) {
            if (member.getRoles().stream().anyMatch(r -> r.getName().equals(roleName))) {
                return true;
            }
        }

        return false;
    }
}