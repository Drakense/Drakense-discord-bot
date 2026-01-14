package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.pabloDrakense.drakenseDiscordBot.managers.PermissionManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.*;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;

import java.awt.Color;
import java.util.Set;


public class PermissionSlashCommand {

    private final DrakenseDiscordBotPlugin plugin;
    private final PermissionManager permissionManager;

    public PermissionSlashCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.permissionManager = plugin.getPermissionManager();
    }


    public void executeAdd(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden gestionar permisos").setEphemeral(true).queue();
            return;
        }

        String command = event.getOption("comando", OptionMapping::getAsString);
        User user = event.getOption("usuario", OptionMapping::getAsUser);
        Role role = event.getOption("rol", OptionMapping::getAsRole);

        if (command == null) {
            event.reply("Debes especificar el nombre del comando").setEphemeral(true).queue();
            return;
        }

        if (user == null && role == null) {
            event.reply("Debes especificar un usuario o un rol").setEphemeral(true).queue();
            return;
        }

        StringBuilder response = new StringBuilder("✅ **Permisos agregados:**\n\n");
        response.append("Comando: `").append(command).append("`\n");

        if (user != null) {
            permissionManager.addUserPermission(command, user.getIdLong());
            response.append("Usuario: ").append(user.getAsMention()).append("\n");
        }

        if (role != null) {
            permissionManager.addRolePermission(command, role.getIdLong());
            response.append("Rol: ").append(role.getAsMention()).append("\n");
        }

        event.reply(response.toString()).setEphemeral(true).queue();

        plugin.getLogger().info(String.format(
                "Permisos agregados por %s: comando=%s, user=%s, role=%s",
                event.getUser().getName(),
                command,
                user != null ? user.getName() : "none",
                role != null ? role.getName() : "none"
        ));
    }


    public void executeRemove(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden gestionar permisos").setEphemeral(true).queue();
            return;
        }

        String command = event.getOption("comando", OptionMapping::getAsString);
        User user = event.getOption("usuario", OptionMapping::getAsUser);
        Role role = event.getOption("rol", OptionMapping::getAsRole);

        if (command == null) {
            event.reply("Debes especificar el nombre del comando").setEphemeral(true).queue();
            return;
        }

        if (user == null && role == null) {
            event.reply("Debes especificar un usuario o un rol").setEphemeral(true).queue();
            return;
        }

        StringBuilder response = new StringBuilder();
        boolean anyRemoved = false;

        if (user != null) {
            if (permissionManager.removeUserPermission(command, user.getIdLong())) {
                response.append("Permiso removido del usuario ").append(user.getAsMention()).append("\n");
                anyRemoved = true;
            } else {
                response.append("El usuario ").append(user.getAsMention()).append(" no tenía permiso\n");
            }
        }

        if (role != null) {
            if (permissionManager.removeRolePermission(command, role.getIdLong())) {
                response.append("Permiso removido del rol ").append(role.getAsMention()).append("\n");
                anyRemoved = true;
            } else {
                response.append("El rol ").append(role.getAsMention()).append(" no tenía permiso\n");
            }
        }

        if (!anyRemoved) {
            response.insert(0, "No se removió ningún permiso\n\n");
        }

        event.reply(response.toString()).setEphemeral(true).queue();
    }


    public void executeList(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden ver permisos").setEphemeral(true).queue();
            return;
        }

        String command = event.getOption("comando", OptionMapping::getAsString);

        Guild guild = event.getGuild();
        if (guild == null) {
            event.reply("Error al obtener el servidor").setEphemeral(true).queue();
            return;
        }

        if (command != null) {
            showCommandPermissions(event, guild, command);
        } else {
            showAllPermissions(event, guild);
        }
    }


    public void executeCheck(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden verificar permisos").setEphemeral(true).queue();
            return;
        }

        String command = event.getOption("comando", OptionMapping::getAsString);
        User user = event.getOption("usuario", OptionMapping::getAsUser);

        if (command == null || user == null) {
            event.reply("Debes especificar comando y usuario").setEphemeral(true).queue();
            return;
        }

        Guild guild = event.getGuild();
        if (guild == null) {
            event.reply("Error al obtener el servidor").setEphemeral(true).queue();
            return;
        }

        Member member = guild.getMember(user);
        if (member == null) {
            event.reply("Usuario no encontrado en el servidor").setEphemeral(true).queue();
            return;
        }

        boolean hasPermission = permissionManager.hasPermission(member, command);

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Verificación de Permisos");
        embed.setColor(hasPermission ? Color.GREEN : Color.RED);
        embed.addField("Usuario", user.getAsMention(), true);
        embed.addField("Comando", "`" + command + "`", true);
        embed.addField("Tiene Permiso", hasPermission ? "Sí" : "No", false);

        if (member.hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR)) {
            embed.setFooter("Este usuario es Administrador (siempre tiene permiso)");
        }

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();
    }


    public void executeClear(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden limpiar permisos").setEphemeral(true).queue();
            return;
        }

        String command = event.getOption("comando", OptionMapping::getAsString);

        if (command == null) {
            event.reply("Debes especificar el comando").setEphemeral(true).queue();
            return;
        }

        permissionManager.clearCommandPermissions(command);

        event.reply("Todos los permisos del comando `" + command + "` han sido eliminados")
                .setEphemeral(true).queue();

        plugin.getLogger().info(String.format(
                "Permisos limpiados por %s: comando=%s",
                event.getUser().getName(),
                command
        ));
    }


    private void showCommandPermissions(SlashCommandInteractionEvent event, Guild guild, String command) {
        Set<Long> users = permissionManager.getUserPermissions(command);
        Set<Long> roles = permissionManager.getRolePermissions(command);

        if (users.isEmpty() && roles.isEmpty()) {
            event.reply("El comando `" + command + "` no tiene permisos personalizados configurados")
                    .setEphemeral(true).queue();
            return;
        }

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Permisos del comando: " + command);
        embed.setColor(Color.BLUE);

        if (!users.isEmpty()) {
            StringBuilder userList = new StringBuilder();
            for (Long userId : users) {
                Member member = guild.getMemberById(userId);
                if (member != null) {
                    userList.append(member.getAsMention()).append("\n");
                } else {
                    userList.append("<@").append(userId).append("> *(no encontrado)*\n");
                }
            }
            embed.addField("Usuarios (" + users.size() + ")", userList.toString(), false);
        }

        if (!roles.isEmpty()) {
            StringBuilder roleList = new StringBuilder();
            for (Long roleId : roles) {
                Role role = guild.getRoleById(roleId);
                if (role != null) {
                    roleList.append(role.getAsMention()).append("\n");
                } else {
                    roleList.append("<@&").append(roleId).append("> *(no encontrado)*\n");
                }
            }
            embed.addField("Roles (" + roles.size() + ")", roleList.toString(), false);
        }

        embed.setFooter("Los administradores siempre tienen acceso a todos los comandos");

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();
    }

    private void showAllPermissions(SlashCommandInteractionEvent event, Guild guild) {
        Set<String> commands = permissionManager.getCommandsWithPermissions();

        if (commands.isEmpty()) {
            event.reply("No hay comandos con permisos personalizados configurados")
                    .setEphemeral(true).queue();
            return;
        }

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Comandos con Permisos Personalizados");
        embed.setColor(Color.BLUE);

        for (String command : commands) {
            Set<Long> users = permissionManager.getUserPermissions(command);
            Set<Long> roles = permissionManager.getRolePermissions(command);

            StringBuilder info = new StringBuilder();

            if (!users.isEmpty()) {
                info.append("👤 ").append(users.size()).append(" usuario(s)\n");
            }

            if (!roles.isEmpty()) {
                info.append("📋 ").append(roles.size()).append(" rol(es)\n");
            }

            embed.addField("`" + command + "`", info.toString(), true);
        }

        embed.setFooter("Usa /perms list comando:<nombre> para ver detalles de un comando específico");

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();
    }

    private boolean isAdmin(SlashCommandInteractionEvent event) {
        Member member = event.getMember();
        return member != null && member.hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR);
    }
}