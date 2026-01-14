package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import net.md_5.bungee.api.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BroadcastCommand implements CommandExecutor {

    private static final Pattern HEX_PATTERN = Pattern.compile("<c:#([A-Fa-f0-9]{6})>");
    private static final Pattern BOLD_PATTERN = Pattern.compile("<bold>(.*?)</bold>");

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("drakense.broadcast")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("§e§lUso: §f/pabloBroadcast <mensaje>");
            sender.sendMessage("§7Formatos disponibles:");
            sender.sendMessage("  §f<bold>texto</bold> §7- Negrita");
            sender.sendMessage("  §f<c:#RRGGBB>texto</c> §7- Color hexadecimal");
            sender.sendMessage("  §f&c texto §7- Códigos de color Minecraft (&0-9, &a-f)");
            sender.sendMessage("  §f&l texto §7- Negrita");
            sender.sendMessage("  §f&o texto §7- Cursiva");
            sender.sendMessage("  §f&n texto §7- Subrayado");
            sender.sendMessage("  §f&m texto §7- Tachado");
            sender.sendMessage("  §f&k texto §7- Ofuscado");
            sender.sendMessage("  §f&r texto §7- Reset");
            sender.sendMessage("");
            return true;
        }

        String rawMessage = String.join(" ", args);
        String formattedMessage = formatMessage(rawMessage);

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage(formattedMessage);
        Bukkit.broadcastMessage("");

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.0f, 1.0f);
        }

        sender.sendMessage("§aMensaje enviado a todos los jugadores");
        return true;
    }

    private String formatMessage(String message) {
        String result = message;

        Matcher boldMatcher = BOLD_PATTERN.matcher(result);
        StringBuffer sb = new StringBuffer();

        while (boldMatcher.find()) {
            String content = boldMatcher.group(1);
            String formatted = ChatColor.BOLD + formatHex(translateColorCodes(content)) + ChatColor.RESET;
            boldMatcher.appendReplacement(sb, Matcher.quoteReplacement(formatted));
        }
        boldMatcher.appendTail(sb);
        result = sb.toString();

        result = formatHex(result);

        result = translateColorCodes(result);

        return result;
    }


    private String translateColorCodes(String message) {
        Pattern colorPattern = Pattern.compile("&([0-9a-fk-or])");
        Matcher matcher = colorPattern.matcher(message);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String code = matcher.group(1);
            ChatColor color = getColorFromCode(code);

            if (color != null) {
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(color.toString()));
            }
        }
        matcher.appendTail(buffer);

        return buffer.toString();
    }

    private ChatColor getColorFromCode(String code) {
        switch (code.toLowerCase()) {
            case "0": return ChatColor.BLACK;
            case "1": return ChatColor.DARK_BLUE;
            case "2": return ChatColor.DARK_GREEN;
            case "3": return ChatColor.DARK_AQUA;
            case "4": return ChatColor.DARK_RED;
            case "5": return ChatColor.DARK_PURPLE;
            case "6": return ChatColor.GOLD;
            case "7": return ChatColor.GRAY;
            case "8": return ChatColor.DARK_GRAY;
            case "9": return ChatColor.BLUE;
            case "a": return ChatColor.GREEN;
            case "b": return ChatColor.AQUA;
            case "c": return ChatColor.RED;
            case "d": return ChatColor.LIGHT_PURPLE;
            case "e": return ChatColor.YELLOW;
            case "f": return ChatColor.WHITE;

            case "k": return ChatColor.MAGIC;
            case "l": return ChatColor.BOLD;
            case "m": return ChatColor.STRIKETHROUGH;
            case "n": return ChatColor.UNDERLINE;
            case "o": return ChatColor.ITALIC;
            case "r": return ChatColor.RESET;

            default: return null;
        }
    }


    private String formatHex(String message) {
        Matcher matcher = HEX_PATTERN.matcher(message);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String hex = matcher.group(1);
            try {
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(ChatColor.of("#" + hex).toString()));
            } catch (Exception e) {
                matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(buffer);

        String result = buffer.toString();
        result = result.replace("</c>", ChatColor.RESET.toString());

        return result;
    }
}