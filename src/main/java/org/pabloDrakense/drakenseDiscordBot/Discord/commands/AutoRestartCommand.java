package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;

public class AutoRestartCommand implements CommandExecutor {

    private final DrakenseDiscordBotPlugin plugin;

    public AutoRestartCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("drakense.autorestart")) {
            sender.sendMessage("No tienes permisos para usar este comando");
            return true;
        }

        if (args.length != 1) {
            sender.sendMessage("Uso: /autoRestart <true|false>");
            return true;
        }

        String arg = args[0].toLowerCase();

        if (!arg.equals("true") && !arg.equals("false")) {
            sender.sendMessage("Argumento invalido. Usa: true o false");
            return true;
        }

        boolean enabled = arg.equals("true");
        plugin.getAutoRestartManager().setEnabled(enabled);

        if (enabled) {
            sender.sendMessage("Auto-restart activado");
            sender.sendMessage("El servidor se reiniciara automaticamente a la 1:00 AM (ARG)");
        } else {
            sender.sendMessage("Auto-restart desactivado");
        }

        return true;
    }
}