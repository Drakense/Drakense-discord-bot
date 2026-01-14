package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

import java.awt.Color;
import java.lang.management.ManagementFactory;


public class StatusSlashCommand {

    private final DrakenseDiscordBotPlugin plugin;

    public StatusSlashCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void execute(SlashCommandInteractionEvent event) {
        if (!isAdmin(event)) {
            event.reply("Solo administradores pueden ver el estado del sistema").setEphemeral(true).queue();
            return;
        }

        event.deferReply(true).queue();

        try {
            EmbedBuilder embed = new EmbedBuilder();
            embed.setTitle("Estado del Sistema");
            embed.setColor(Color.BLUE);

            addDiscordStatus(embed);

            addManagersStatus(embed);

            addServerStatus(embed);

            addReloadStatus(embed);

            embed.setFooter("Drakense Discord Bot", event.getGuild() != null ? event.getGuild().getIconUrl() : null);
            embed.setTimestamp(java.time.Instant.now());

            event.getHook().sendMessageEmbeds(embed.build()).setEphemeral(true).queue();

        } catch (Exception e) {
            plugin.getLogger().severe("Error al generar estado: " + e.getMessage());
            event.getHook().sendMessage("Error al obtener estado del sistema").setEphemeral(true).queue();
        }
    }

    private void addDiscordStatus(EmbedBuilder embed) {
        StringBuilder discordStatus = new StringBuilder();

        if (plugin.getDiscordBot() != null && plugin.getDiscordBot().getJda() != null) {
            JDA jda = plugin.getDiscordBot().getJda();

            discordStatus.append("**Conexión:** ✅ Activa\n");
            discordStatus.append("**Estado:** `").append(jda.getStatus()).append("`\n");
            discordStatus.append("**Ping:** `").append(jda.getGatewayPing()).append("ms`\n");
            discordStatus.append("**Servidores:** `").append(jda.getGuilds().size()).append("`\n");
            discordStatus.append("**Usuarios (caché):** `").append(jda.getUsers().size()).append("`\n");

            if (jda.getShardInfo() != null) {
                discordStatus.append("**Shard:** `")
                        .append(jda.getShardInfo().getShardId())
                        .append("/")
                        .append(jda.getShardInfo().getShardTotal())
                        .append("`\n");
            }
        } else {
            discordStatus.append("Bot no conectado");
        }

        embed.addField("Bot de Discord", discordStatus.toString(), false);
    }

    private void addManagersStatus(EmbedBuilder embed) {
        StringBuilder managers = new StringBuilder();

        managers.append("**Permission Manager:** ")
                .append(plugin.getPermissionManager() != null ? "Activo" : "Inactivo")
                .append("\n");

        managers.append("**Tag Manager:** ")
                .append(plugin.getTagManager() != null ? "Activo" : "Inactivo")
                .append("\n");

        managers.append("**Banlist Manager:** ")
                .append(plugin.getBanlistManager() != null ? "Activo" : "Inactivo")
                .append("\n");

        managers.append("**Reload Manager:** ")
                .append(plugin.getReloadManager() != null ? "Activo" : "Inactivo")
                .append("\n");

        if (plugin.getPermissionManager() != null) {
            int commandsWithPerms = plugin.getPermissionManager().getCommandsWithPermissions().size();
            managers.append("**Comandos con permisos:** `").append(commandsWithPerms).append("`\n");
        }

        embed.addField("⚙Managers", managers.toString(), false);
    }

    private void addServerStatus(EmbedBuilder embed) {
        StringBuilder server = new StringBuilder();

        String version = plugin.getDescription().getVersion();
        server.append("**Versión Plugin:** `").append(version).append("`\n");

        String bukkitVersion = org.bukkit.Bukkit.getVersion();
        server.append("**Servidor:** `").append(bukkitVersion).append("`\n");

        int online = org.bukkit.Bukkit.getOnlinePlayers().size();
        int max = org.bukkit.Bukkit.getMaxPlayers();
        server.append("**Jugadores:** `").append(online).append("/").append(max).append("`\n");

        try {
            double tps = org.bukkit.Bukkit.getTPS()[0];
            String tpsColor = tps > 19.5 ? "🟢" : tps > 18.0 ? "🟡" : "🔴";
            server.append("**TPS:** ").append(tpsColor).append(" `")
                    .append(String.format("%.2f", tps)).append("`\n");
        } catch (Exception ignored) {
        }

        long uptimeMs = ManagementFactory.getRuntimeMXBean().getUptime();
        String uptime = formatUptime(uptimeMs);
        server.append("**Uptime:** `").append(uptime).append("`");

        embed.addField("🖥Servidor Minecraft", server.toString(), false);
    }

    private void addReloadStatus(EmbedBuilder embed) {
        StringBuilder reload = new StringBuilder();

        if (plugin.getReloadManager() != null) {
            boolean isReloading = plugin.getReloadManager().isReloading();

            reload.append("**Estado:** ")
                    .append(isReloading ? "Recargando..." : "✅ Listo")
                    .append("\n");

            if (!isReloading) {
                reload.append("\nUsa `/reboot` para recargar el plugin");
            }
        } else {
            reload.append("Reload Manager no disponible");
        }

        embed.addField("Sistema de Recarga", reload.toString(), false);
    }

    private String formatUptime(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours % 24, minutes % 60);
        } else if (hours > 0) {
            return String.format("%dh %dm %ds", hours, minutes % 60, seconds % 60);
        } else if (minutes > 0) {
            return String.format("%dm %ds", minutes, seconds % 60);
        } else {
            return String.format("%ds", seconds);
        }
    }

    private boolean isAdmin(SlashCommandInteractionEvent event) {
        Member member = event.getMember();
        return member != null && member.hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR);
    }
}