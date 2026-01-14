package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.pabloDrakense.drakenseDiscordBot.managers.BanlistManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import java.util.ArrayList;

import java.awt.Color;
import java.util.List;
import java.util.Map;

public class BanlistSlashCommand {

    private final DrakenseDiscordBotPlugin plugin;
    private final BanlistManager banlistManager;

    private static final String[] ALLOWED_ROLES = {
            "│Manager", "│Admin", "│Mod", "│Regulator",
            "│Orientador", "│Helper", "│T-Helper"
    };

    public BanlistSlashCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.banlistManager = plugin.getBanlistManager();
    }

    public void executeAdd(SlashCommandInteractionEvent event) {
        if (!hasPermission(event)) {
            event.reply("No tienes permisos para usar este comando").setEphemeral(true).queue();
            return;
        }

        String usuario = event.getOption("usuario", OptionMapping::getAsString);
        String infraccion = event.getOption("infraccion", OptionMapping::getAsString);
        String sancion = event.getOption("sancion", OptionMapping::getAsString);
        String staff = event.getOption("staff", OptionMapping::getAsString);
        String plataforma = event.getOption("plataforma", OptionMapping::getAsString);

        if (usuario == null || infraccion == null || sancion == null || staff == null || plataforma == null) {
            event.reply("Faltan parámetros").setEphemeral(true).queue();
            return;
        }

        banlistManager.addBan(usuario, infraccion, sancion, staff, plataforma, List.of("Sin archivos adjuntos"));

        EmbedBuilder embed = new EmbedBuilder();
        embed.setDescription("**" + usuario + "** ha sido agregado a la lista de baneados.");
        embed.setColor(Color.GREEN);
        embed.setAuthor("Banlist");

        event.reply("").addEmbeds(embed.build()).setEphemeral(true).queue();
    }

    public void executeList(SlashCommandInteractionEvent event) {
        if (!hasPermission(event)) {
            event.reply("No tienes permisos para usar este comando").setEphemeral(true).queue();
            return;
        }

        List<Map<String, Object>> banlist = banlistManager.loadBanlist();

        if (banlist.isEmpty()) {
            event.reply("No hay personas baneadas registradas.").setEphemeral(true).queue();
            return;
        }

        int showLast = plugin.getConfig().getInt("banlist.show_last", 10);
        int start = Math.max(0, banlist.size() - showLast);
        List<Map<String, Object>> toShow = banlist.subList(start, banlist.size());

        List<EmbedBuilder> embeds = new ArrayList<>();
        for (Map<String, Object> ban : toShow) {
            EmbedBuilder embed = new EmbedBuilder();
            embed.setColor(Color.RED);
            embed.setAuthor("Banlist");

            String description = "**" + ban.get("usuario") + "**\n" +
                    "**Infraccion:** " + ban.get("infraccion") + "\n" +
                    "**Sancion:** " + ban.get("sancion") + "\n" +
                    "**Staff encargado:** " + ban.get("staff") + "\n" +
                    "**Pruebas:**\n";

            @SuppressWarnings("unchecked")
            List<String> pruebas = (List<String>) ban.get("pruebas");
            for (String prueba : pruebas) {
                description += prueba + "\n";
            }

            description += "**Discord o Minecraft:** " + ban.get("plataforma");

            embed.setDescription(description);
            embeds.add(embed);
        }

        var reply = event.reply("**Últimas " + toShow.size() + " entradas:**").setEphemeral(true);

        for (int i = 0; i < Math.min(embeds.size(), 10); i++) {
            reply = reply.addEmbeds(embeds.get(i).build());
        }

        reply.queue();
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