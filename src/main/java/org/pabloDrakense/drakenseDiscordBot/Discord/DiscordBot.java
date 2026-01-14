package org.pabloDrakense.drakenseDiscordBot.Discord;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.pabloDrakense.drakenseDiscordBot.Discord.listeners.*;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.cache.CacheFlag;
import net.dv8tion.jda.api.utils.MemberCachePolicy;

import java.util.logging.Level;

public class DiscordBot {

    private final DrakenseDiscordBotPlugin plugin;
    private JDA jda;

    public DiscordBot(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() throws Exception {
        String token = plugin.getConfig().getString("discord.token");

        if (token == null || token.isEmpty()) {
            throw new IllegalStateException("Discord token no configurado en config.yml");
        }

        plugin.getLogger().info("Iniciando bot de Discord...");

        jda = JDABuilder.createDefault(token)
                .enableIntents(
                        GatewayIntent.GUILD_MEMBERS,
                        GatewayIntent.GUILD_MESSAGES,
                        GatewayIntent.MESSAGE_CONTENT,
                        GatewayIntent.GUILD_VOICE_STATES
                )
                .enableCache(CacheFlag.VOICE_STATE)
                .setMemberCachePolicy(MemberCachePolicy.ALL)
                .setActivity(Activity.playing("drakense.top"))
                .build();

        jda.awaitReady();

        plugin.getLogger().info("Bot conectado como: " + jda.getSelfUser().getAsTag());

        for (Guild guild : jda.getGuilds()) {
            guild.loadMembers().onSuccess(members -> {
                plugin.getLogger().info("Cargados " + members.size() + " miembros del servidor: " + guild.getName());
            });
        }

        registerListeners();
        registerSlashCommands();

        plugin.getLogger().info("Comandos slash registrados");
        plugin.getLogger().info("Bot totalmente funcional");
    }

    private void registerListeners() {
        CommandListener commandListener = new CommandListener(plugin);
        jda.addEventListener(commandListener);

        plugin.getLogger().info("CommandListener registrado correctamente");
    }

    private void registerSlashCommands() {
        try {
            OptionData regionOption = new OptionData(OptionType.STRING, "region", "Region", true)
                    .addChoice("SA", "SA")
                    .addChoice("EU", "EU")
                    .addChoice("AS", "AS")
                    .addChoice("NA", "NA");

            OptionData modalityOption = new OptionData(OptionType.STRING, "modalidad", "Modalidad", true)
                    .addChoice("NethPot", "NethPot")
                    .addChoice("Sword", "Sword")
                    .addChoice("CrystalPvP", "CrystalPvP")
                    .addChoice("MacePvP", "MacePvP")
                    .addChoice("DiamondPot", "DiamondPot");

            OptionData tierOption = new OptionData(OptionType.STRING, "tier", "Tier", true)
                    .addChoice("LT5", "LT5")
                    .addChoice("LT4", "LT4")
                    .addChoice("LT3", "LT3")
                    .addChoice("LT2", "LT2")
                    .addChoice("LT1", "LT1")
                    .addChoice("HT5", "HT5")
                    .addChoice("HT4", "HT4")
                    .addChoice("HT3", "HT3")
                    .addChoice("HT2", "HT2")
                    .addChoice("HT1", "HT1");

            jda.updateCommands().addCommands(
                    Commands.slash("results", "Asigna tier y tag a un usuario testeado")
                            .addOption(OptionType.USER, "usuario", "Usuario de Discord", true)
                            .addOption(OptionType.STRING, "nickname", "Nickname de Minecraft", true)
                            .addOptions(regionOption)
                            .addOptions(modalityOption)
                            .addOptions(tierOption),

                    Commands.slash("cheaterlist", "Agrega un usuario a la cheaterlist")
                            .addOption(OptionType.USER, "usuario", "Usuario a sancionar", true)
                            .addOption(OptionType.STRING, "nombremc", "Nombre de Minecraft", true)
                            .addOption(OptionType.STRING, "razon", "Razon de la sancion", true)
                            .addOption(OptionType.STRING, "duracion", "Duracion (0 para permanente)", true),

                    Commands.slash("banadd", "Agrega un usuario a la lista de baneados")
                            .addOption(OptionType.STRING, "usuario", "Usuario o nombre MC", true)
                            .addOption(OptionType.STRING, "infraccion", "Motivo de la infraccion", true)
                            .addOption(OptionType.STRING, "sancion", "Tipo de sancion", true)
                            .addOption(OptionType.STRING, "staff", "Staff encargado", true)
                            .addOption(OptionType.STRING, "plataforma", "Discord o Minecraft", true),

                    Commands.slash("banlist", "Muestra la lista de personas baneadas"),

                    Commands.slash("configuracion", "Configura un rol de tier")
                            .addOption(OptionType.STRING, "modalidad", "Modalidad (NethPot, Sword, CrystalPvP, MacePvP, DiamondPot)", true)
                            .addOption(OptionType.STRING, "tier", "Tier (HT1-HT5, LT1-LT5)", true)
                            .addOption(OptionType.ROLE, "rol", "Rol de Discord a asignar", true),

                    Commands.slash("ver_config", "Muestra la configuracion actual de roles"),

                    Commands.slash("set_canal", "Configura un canal del sistema")
                            .addOption(OptionType.STRING, "tipo", "Tipo de canal (results o cheaterlist)", true)
                            .addOption(OptionType.STRING, "canal", "Mencion del canal (#canal)", true),

                    Commands.slash("set_guild", "Configura el servidor donde trabajara el bot"),

                    Commands.slash("stats", "Ver estadísticas de tests")
                            .addSubcommands(
                                    new SubcommandData("personal", "Ver tus propias estadísticas"),

                                    new SubcommandData("top", "Ver el ranking de testers")
                                            .addOption(OptionType.INTEGER, "limit", "Cantidad de testers a mostrar (máx 50)", false),

                                    new SubcommandData("tester", "Ver estadísticas de un tester específico")
                                            .addOption(OptionType.USER, "usuario", "Usuario a consultar", true),

                                    new SubcommandData("reset", "Resetear estadísticas de un tester (Admin)")
                                            .addOption(OptionType.USER, "usuario", "Usuario a resetear", true)
                            ),

                    Commands.slash("perms", "Gestiona permisos de comandos")
                            .addSubcommands(
                                    new SubcommandData("add", "Agregar permiso a usuario o rol")
                                            .addOption(OptionType.STRING, "comando", "Nombre del comando", true)
                                            .addOption(OptionType.USER, "usuario", "Usuario (opcional)", false)
                                            .addOption(OptionType.ROLE, "rol", "Rol (opcional)", false),

                                    new SubcommandData("remove", "Remover permiso de usuario o rol")
                                            .addOption(OptionType.STRING, "comando", "Nombre del comando", true)
                                            .addOption(OptionType.USER, "usuario", "Usuario (opcional)", false)
                                            .addOption(OptionType.ROLE, "rol", "Rol (opcional)", false),

                                    new SubcommandData("list", "Listar permisos")
                                            .addOption(OptionType.STRING, "comando", "Comando especifico (opcional)", false),

                                    new SubcommandData("check", "Verificar permiso de un usuario")
                                            .addOption(OptionType.STRING, "comando", "Nombre del comando", true)
                                            .addOption(OptionType.USER, "usuario", "Usuario a verificar", true),

                                    new SubcommandData("clear", "Limpiar todos los permisos de un comando")
                                            .addOption(OptionType.STRING, "comando", "Nombre del comando", true)
                            ),

                    Commands.slash("reboot", "Reinicia los sistemas del bot"),

                    Commands.slash("status", "Muestra el estado del sistema")

            ).queue(
                    success -> plugin.getLogger().info("Comandos slash actualizados en Discord"),
                    error -> plugin.getLogger().log(Level.WARNING, "Error al actualizar comandos", error)
            );

        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Error al registrar comandos slash", e);
        }
    }

    public void shutdown() {
        if (jda != null) {
            plugin.getLogger().info("Cerrando conexion con Discord...");
            jda.shutdown();
        }
    }

    public JDA getJda() {
        return jda;
    }
}