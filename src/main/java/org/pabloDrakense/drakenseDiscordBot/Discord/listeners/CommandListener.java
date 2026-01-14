package org.pabloDrakense.drakenseDiscordBot.Discord.listeners;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.pabloDrakense.drakenseDiscordBot.Discord.commands.*;
import org.pabloDrakense.drakenseDiscordBot.managers.PermissionManager;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;

public class CommandListener extends ListenerAdapter {
    private final DrakenseDiscordBotPlugin plugin;
    private final PermissionManager permissionManager;

    private final ResultsSlashCommand resultsCommand;
    private final CheaterlistSlashCommand cheaterlistCommand;
    private final BanlistSlashCommand banlistCommand;
    private final ConfigurationSlashCommand configCommand;
    private final PermissionSlashCommand permissionCommand;
    private final StatusSlashCommand statusCommand;
    private final SetGuildSlashCommand setGuildCommand;

    public CommandListener(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.permissionManager = plugin.getPermissionManager();

        this.resultsCommand = new ResultsSlashCommand(plugin);
        this.cheaterlistCommand = new CheaterlistSlashCommand(plugin);
        this.banlistCommand = new BanlistSlashCommand(plugin);
        this.configCommand = new ConfigurationSlashCommand(plugin);
        this.permissionCommand = new PermissionSlashCommand(plugin);
        this.statusCommand = new StatusSlashCommand(plugin);
        this.setGuildCommand = new SetGuildSlashCommand(plugin);

        plugin.getLogger().info("Command handlers inicializados");
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        String commandName = event.getName();
        String subcommandName = event.getSubcommandName();

        if (plugin.getConfig().getBoolean("debug.log_discord", false)) {
            plugin.getLogger().info("Comando ejecutado: /" + commandName +
                    (subcommandName != null ? " " + subcommandName : "") +
                    " por " + event.getUser().getName());
        }

        if (!commandName.equals("reboot") && !commandName.equals("perms") && !commandName.equals("status") && !commandName.equals("set_guild")) {
            Member member = event.getMember();
            if (member != null && !member.hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR)) {
                if (!permissionManager.hasPermission(member, commandName)) {
                    event.reply("No tienes permisos para usar este comando").setEphemeral(true).queue();
                    return;
                }
            }
        }

        try {
            switch (commandName) {
                case "results" -> resultsCommand.execute(event);

                case "cheaterlist" -> cheaterlistCommand.execute(event);

                case "banadd" -> banlistCommand.executeAdd(event);
                case "banlist" -> banlistCommand.executeList(event);

                case "configuracion" -> configCommand.executeSetRole(event);
                case "ver_config" -> configCommand.executeShowConfig(event);
                case "set_canal" -> configCommand.executeSetChannel(event);
                case "set_guild" -> setGuildCommand.execute(event);

                case "perms" -> handlePermsCommand(event, subcommandName);

                case "reboot" -> handleReboot(event);

                case "status" -> statusCommand.execute(event);

                default -> {
                    plugin.getLogger().warning("Comando no implementado: /" + commandName);
                    event.reply("Comando no implementado: `/" + commandName + "`").setEphemeral(true).queue();
                }
            }

        } catch (Exception e) {
            plugin.getLogger().severe("Error ejecutando comando: /" + commandName);
            plugin.getLogger().severe("Usuario: " + event.getUser().getName());
            plugin.getLogger().severe("Error: " + e.getMessage());
            e.printStackTrace();

            if (!event.isAcknowledged()) {
                event.reply("Error interno al ejecutar el comando. Revisa la consola del servidor.").setEphemeral(true).queue();
            } else {
                event.getHook().sendMessage("Error interno al ejecutar el comando.").setEphemeral(true).queue();
            }
        }
    }

    private void handlePermsCommand(SlashCommandInteractionEvent event, String subcommand) {
        if (subcommand == null) {
            event.reply("Debes especificar un subcomando").setEphemeral(true).queue();
            return;
        }

        switch (subcommand) {
            case "add" -> permissionCommand.executeAdd(event);
            case "remove" -> permissionCommand.executeRemove(event);
            case "list" -> permissionCommand.executeList(event);
            case "check" -> permissionCommand.executeCheck(event);
            case "clear" -> permissionCommand.executeClear(event);
            default -> event.reply("Subcomando desconocido").setEphemeral(true).queue();
        }
    }

    private void handleReboot(SlashCommandInteractionEvent event) {
        if (event.getMember() == null || !event.getMember().hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR)) {
            event.reply("Solo administradores pueden usar este comando").setEphemeral(true).queue();
            return;
        }

        if (plugin.getReloadManager().isReloading()) {
            event.reply("Ya hay una recarga en progreso. Por favor espera.").setEphemeral(true).queue();
            return;
        }

        event.reply("Iniciando recarga del plugin...\nEsto puede tardar unos segundos.").setEphemeral(true).queue();

        plugin.getReloadManager().reloadPlugin().thenAccept(result -> {
            event.getHook().sendMessage(result.getDetailedReport()).setEphemeral(true).queue();

            plugin.getLogger().info("Recarga completada por " + event.getUser().getName() +
                    " - Resultado: " + (result.success ? "Exito" : "Fallo"));
        }).exceptionally(throwable -> {
            event.getHook().sendMessage(
                    "**Error critico durante la recarga**\n" +
                            "Error: `" + throwable.getMessage() + "`\n\n" +
                            "Revisa la consola del servidor para mas detalles."
            ).setEphemeral(true).queue();

            plugin.getLogger().severe("Error critico en /reboot: " + throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
    }
}