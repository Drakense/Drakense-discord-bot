package org.pabloDrakense.drakenseDiscordBot.Discord.commands;

import org.bukkit.Sound;
import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.pabloDrakense.drakenseDiscordBot.managers.TagManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.*;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.awt.Color;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class ResultsSlashCommand {

    private final DrakenseDiscordBotPlugin plugin;
    private final TagManager tagManager;

    private static final String[] TESTER_ROLES = {
            "│Tester-Sword", "│Tester-Mace", "│Tester-Nethpot",
            "│Tester-Crystal", "│Lead-Tester", "│Tester", "│Tester-MaceSpear"
    };

    private static final String[] MODALITIES = {"NethPot", "Sword", "CrystalPvP", "MacePvP", "DiamondPot", "MaceSpear"};
    private static final String[] REGIONS = {"SA", "EU", "AS", "NA"};

    private long resultsChannelId;

    public ResultsSlashCommand(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.tagManager = plugin.getTagManager();
        this.resultsChannelId = plugin.getConfig().getLong("discord.results_channel_id", 1409308425577562172L);
    }

    public void execute(SlashCommandInteractionEvent event) {
        event.deferReply(true).queue();

        User discordUser = event.getOption("usuario", OptionMapping::getAsUser);
        String minecraftNick = event.getOption("nickname", OptionMapping::getAsString);
        String region = event.getOption("region", OptionMapping::getAsString);
        String modalityName = event.getOption("modalidad", OptionMapping::getAsString);
        String tierName = event.getOption("tier", OptionMapping::getAsString);

        if (discordUser == null || minecraftNick == null || region == null || modalityName == null || tierName == null) {
            event.getHook().sendMessage("Faltan parámetros requeridos").setEphemeral(true).queue();
            return;
        }

        final String finalRegion = region.toUpperCase();
        if (!isValidRegion(finalRegion)) {
            event.getHook().sendMessage("Región inválida. Usa: SA, EU, AS, NA").setEphemeral(true).queue();
            return;
        }

        if (!isValidModality(modalityName)) {
            event.getHook().sendMessage("Modalidad inválida. Usa: " + String.join(", ", MODALITIES)).setEphemeral(true).queue();
            return;
        }

        Guild guild = event.getGuild();
        if (guild == null) {
            event.getHook().sendMessage("Error: No se pudo obtener el servidor").setEphemeral(true).queue();
            return;
        }

        final String finalMinecraftNick = minecraftNick;
        final String finalModalityName = modalityName;
        final String finalTierName = tierName;
        final User finalDiscordUser = discordUser;

        guild.retrieveMemberById(discordUser.getId()).queue(
                targetMember -> {
                    plugin.getLogger().info("Usuario encontrado: " + targetMember.getEffectiveName());
                    processResults(event, targetMember, finalDiscordUser, finalMinecraftNick, finalRegion, finalModalityName, finalTierName, guild);
                },
                error -> {
                    plugin.getLogger().severe("Error al buscar usuario " + finalDiscordUser.getName() + ": " + error.getMessage());
                    event.getHook().sendMessage(
                            "Error: No se pudo encontrar al usuario en el servidor.\n" +
                                    "Usuario: " + finalDiscordUser.getAsMention() + " (" + finalDiscordUser.getName() + ")\n" +
                                    "ID: " + finalDiscordUser.getId() + "\n\n" +
                                    "Verifica que el usuario esté en el servidor."
                    ).setEphemeral(true).queue();
                }
        );
    }

    private void processResults(SlashCommandInteractionEvent event, Member targetMember,
                                User discordUser, String minecraftNick, String region,
                                String modalityName, String tierName, Guild guild) {

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String modalityKey = modalityName.toLowerCase().replace("pvp", "");
                String tierKey = tierName.toLowerCase();
                long tierRoleId = plugin.getConfig().getLong("roles.tiers." + modalityKey + "." + tierKey, 0L);

                if (tierRoleId == 0) {
                    event.getHook().sendMessage("Rol de tier no configurado: " + modalityName + " " + tierName).setEphemeral(true).queue();
                    return;
                }

                Role tierRole = guild.getRoleById(tierRoleId);
                if (tierRole == null) {
                    event.getHook().sendMessage("Rol de tier no encontrado (ID: " + tierRoleId + ")").setEphemeral(true).queue();
                    return;
                }

                updateDiscordRoles(guild, targetMember, modalityName, tierRole);

                sendResultsEmbed(event, discordUser, minecraftNick, region, modalityName, tierRole, targetMember);

                assignMinecraftTagImproved(event, discordUser, minecraftNick, modalityName, tierName, tierRole);

                sendToBackend(event.getUser().getName(), event.getUser().getId(), discordUser.getName(),
                        discordUser.getId(), minecraftNick, modalityName, tierName, region);

                plugin.getTesterStatsManager().incrementTestCount(
                        event.getUser().getId(),
                        event.getUser().getName()
                );

            } catch (Exception e) {
                plugin.getLogger().severe("Error en /results: " + e.getMessage());
                e.printStackTrace();
                event.getHook().sendMessage("Error al procesar resultados").setEphemeral(true).queue();
            }
        });
    }

    private void updateDiscordRoles(Guild guild, Member member, String modalityName, Role newTierRole) {
        String modalityKey = modalityName.toLowerCase().replace("pvp", "");

        for (Role role : member.getRoles()) {
            String configPath = "roles.tiers." + modalityKey + ".";

            boolean isModalityTier = false;
            for (String tier : new String[]{"ht1", "ht2", "ht3", "ht4", "ht5", "lt1", "lt2", "lt3", "lt4", "lt5"}) {
                long configRoleId = plugin.getConfig().getLong(configPath + tier, 0L);
                if (configRoleId == role.getIdLong() && !role.equals(newTierRole)) {
                    isModalityTier = true;
                    break;
                }
            }

            if (isModalityTier) {
                guild.removeRoleFromMember(member, role).queue(
                        success -> plugin.getLogger().info("Rol " + role.getName() + " removido de " + member.getEffectiveName()),
                        error -> plugin.getLogger().warning("Error al remover rol: " + error.getMessage())
                );
            }
        }

        guild.addRoleToMember(member, newTierRole).queue(
                success -> plugin.getLogger().info("Rol " + newTierRole.getName() + " asignado a " + member.getEffectiveName()),
                error -> plugin.getLogger().warning("Error al añadir rol: " + error.getMessage())
        );
    }

    private void sendResultsEmbed(SlashCommandInteractionEvent event, User testUser, String mcNick,
                                  String region, String modalityName, Role tierRole, Member targetMember) {

        Guild guild = event.getGuild();
        if (guild == null) return;

        TextChannel channel = guild.getTextChannelById(resultsChannelId);
        if (channel == null) {
            plugin.getLogger().warning("Canal de resultados no encontrado: " + resultsChannelId);
            return;
        }

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle("Resultados del test");
        embed.setColor(Color.RED);

        String skinUrl = "https://crafthead.net/cube/" + mcNick + "/512.png";
        embed.setThumbnail(skinUrl);

        embed.addField("Tester:", event.getUser().getAsMention(), false);
        embed.addField("Usuario testeado:", testUser.getAsMention(), false);
        embed.addField("Username (MC):", mcNick, false);
        embed.addField("Región:", region, false);
        embed.addField("Modalidad:", modalityName, false);

        String previousRank = getPreviousTierMention(targetMember, modalityName);
        embed.addField("Previous Rank:", previousRank, false);
        embed.addField("Rank Earned:", tierRole.getAsMention(), false);

        channel.sendMessageEmbeds(embed.build()).queue();
    }

    private void assignMinecraftTagImproved(SlashCommandInteractionEvent event, User discordUser,
                                            String mcNick, String modalityName, String tierName, Role tierRole) {

        plugin.getLogger().info("Jugador: " + mcNick);
        plugin.getLogger().info("Modalidad: " + modalityName);
        plugin.getLogger().info("Tier: " + tierName);

        Bukkit.getScheduler().runTask(plugin, () -> {

            Bukkit.getScheduler().runTaskLater(plugin, () -> {

                tagManager.assignTag(mcNick, modalityName, tierName).thenAccept(success -> {

                    if (success) {
                        plugin.getLogger().info("Tag asignado exitosamente a " + mcNick);

                        Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            verifyTagAssignment(mcNick, modalityName, tierName, discordUser, tierRole, event);
                        }, 40L);

                    } else {
                        plugin.getLogger().severe("FALLÓ la asignación del tag a " + mcNick);
                        sendTagFailureNotification(event, discordUser, mcNick, modalityName, tierName);
                    }
                }).exceptionally(throwable -> {
                    plugin.getLogger().severe("EXCEPCIÓN al asignar tag: " + throwable.getMessage());
                    throwable.printStackTrace();
                    sendTagFailureNotification(event, discordUser, mcNick, modalityName, tierName);
                    return null;
                });

            }, 40L);
        });

        String publicMessage = "\n" +
                "§8§m────────────────────────\n" +
                "§6§l  TEST RESULTS\n" +
                "\n" +
                "§7Jugador: §f" + mcNick + "\n" +
                "§7Tester: §f" + event.getUser().getName() + "\n" +
                "§7Modalidad: §e" + modalityName + "\n" +
                "§7Tier: §b" + tierName + "\n" +
                "§8§m────────────────────────\n";

        Bukkit.broadcastMessage(publicMessage);

        for (Player online : Bukkit.getOnlinePlayers()) {
            online.playSound(online.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
        }
    }

    private void verifyTagAssignment(String mcNick, String modalityName, String tierName,
                                     User discordUser, Role tierRole, SlashCommandInteractionEvent event) {


        try {
            org.bukkit.OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(mcNick);
            net.luckperms.api.model.user.User lpUser = plugin.getLuckPerms()
                    .getUserManager()
                    .loadUser(offlinePlayer.getUniqueId())
                    .join();

            if (lpUser == null) {
                plugin.getLogger().severe("No se pudo cargar el usuario de LuckPerms: " + mcNick);
                sendTagFailureNotification(event, discordUser, mcNick, modalityName, tierName);
                return;
            }

            String modalityCode = tagManager.getModalityCode(modalityName);
            String tierCode = tierName.toLowerCase();
            String expectedPermission = "crosstags.tag." + modalityCode + tierCode;

            boolean hasPermission = lpUser.getCachedData().getPermissionData()
                    .checkPermission(expectedPermission).asBoolean();

            if (hasPermission) {
                plugin.getLogger().info("VERIFICADO: El tag fue asignado correctamente");
                sendSuccessDM(discordUser, mcNick, modalityName, tierName, tierRole);
                event.getHook().sendMessage("Resultados procesados correctamente\n" +
                        "Tag verificado y aplicado\n" +
                        "Notificación enviada al usuario").setEphemeral(true).queue();
            } else {
                plugin.getLogger().severe("VERIFICACIÓN FALLÓ: El permiso no está presente");
                plugin.getLogger().severe("Permiso esperado: " + expectedPermission);

                plugin.getLogger().info("Intentando reasignar el tag...");
                tagManager.assignTag(mcNick, modalityName, tierName).thenAccept(retrySuccess -> {
                    if (retrySuccess) {
                        plugin.getLogger().info("Reasignación exitosa");
                        sendSuccessDM(discordUser, mcNick, modalityName, tierName, tierRole);
                        event.getHook().sendMessage("Tag asignado después de reintento").setEphemeral(true).queue();
                    } else {
                        plugin.getLogger().severe("Reasignación falló");
                        sendTagFailureNotification(event, discordUser, mcNick, modalityName, tierName);
                    }
                });
            }

        } catch (Exception e) {
            plugin.getLogger().severe("Error verificando tag: " + e.getMessage());
            e.printStackTrace();
            sendTagFailureNotification(event, discordUser, mcNick, modalityName, tierName);
        }
    }

    private void sendSuccessDM(User discordUser, String mcNick, String modalityName,
                               String tierName, Role tierRole) {

        discordUser.openPrivateChannel().queue(privateChannel -> {
            EmbedBuilder dmEmbed = new EmbedBuilder();
            dmEmbed.setTitle("RESULTADOS SOBRE TU TEST");
            dmEmbed.setColor(Color.GREEN);
            dmEmbed.setDescription("Tu tag ha sido aplicado automáticamente en el servidor de Minecraft.");

            dmEmbed.addField("Modalidad", modalityName, true);
            dmEmbed.addField("Tier Obtenido", tierRole.getAsMention(), true);
            dmEmbed.addField("Username MC", mcNick, false);

            dmEmbed.addField("¿Cómo usar tu tag?",
                    "Conéctate al servidor y usa el comando:\n`/tags`\n\n" +
                            "Allí podrás ver y equipar tu nuevo tag **" + tierName + "**", false);

            dmEmbed.setFooter("Drakense • drakense.top");
            dmEmbed.setTimestamp(java.time.Instant.now());

            privateChannel.sendMessageEmbeds(dmEmbed.build()).queue(
                    success -> plugin.getLogger().info("MD enviado exitosamente a " + discordUser.getName()),
                    error -> plugin.getLogger().warning("No se pudo enviar MD a " + discordUser.getName() +
                            " (puede tener los MDs desactivados)")
            );
        }, error -> {
            plugin.getLogger().warning("No se pudo abrir canal privado con " + discordUser.getName());
        });
    }

    private void sendTagFailureNotification(SlashCommandInteractionEvent event, User discordUser,
                                            String mcNick, String modalityName, String tierName) {

        event.getHook().sendMessage(
                "⚠**ADVERTENCIA**: El tag no pudo ser asignado automáticamente\n\n" +
                        "**Jugador**: " + mcNick + "\n" +
                        "**Modalidad**: " + modalityName + "\n" +
                        "**Tier**: " + tierName + "\n\n" +
                        "**Acción requerida**: Asigna manualmente el permiso:\n" +
                        "`crosstags.tag." + tagManager.getModalityCode(modalityName) + tierName.toLowerCase() + "`\n\n" +
                        "Revisa la consola del servidor para más detalles."
        ).setEphemeral(true).queue();

        discordUser.openPrivateChannel().queue(privateChannel -> {
            privateChannel.sendMessage(
                    "Hubo un problema técnico al asignar tu tag automáticamente.\n\n" +
                            "Un administrador lo asignará manualmente pronto. Disculpa las molestias."
            ).queue();
        }, error -> {});
    }

    private void sendToBackend(String testerName, String testerId, String testedUserName,
                               String testedUserId, String mcNick, String modality,
                               String tier, String region) {

        if (!plugin.getConfig().getBoolean("backend.enabled", false)) {
            plugin.getLogger().info("Backend deshabilitado, no se enviarán datos");
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                plugin.getLogger().info("Enviando datos al backend...");

                boolean success = plugin.getBackendManager().sendTestResult(
                        testerName, testerId, testedUserName, testedUserId,
                        mcNick, modality, tier, region
                );

                if (success) {
                    plugin.getLogger().info("Datos enviados al backend exitosamente");
                } else {
                    plugin.getLogger().warning("Error al enviar datos al backend");
                }

            } catch (Exception e) {
                plugin.getLogger().severe("Error enviando al backend: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    private String getPreviousTierMention(Member member, String modalityName) {
        String modalityKey = modalityName.toLowerCase().replace("pvp", "");
        String configPath = "roles.tiers." + modalityKey + ".";

        StringBuilder mentions = new StringBuilder();
        for (Role role : member.getRoles()) {
            for (String tier : new String[]{"ht1", "ht2", "ht3", "ht4", "ht5", "lt1", "lt2", "lt3", "lt4", "lt5"}) {
                long configRoleId = plugin.getConfig().getLong(configPath + tier, 0L);
                if (configRoleId == role.getIdLong()) {
                    if (mentions.length() > 0) mentions.append(" ");
                    mentions.append(role.getAsMention());
                    break;
                }
            }
        }

        return mentions.length() > 0 ? mentions.toString() : "Ninguno";
    }

    private boolean isValidRegion(String region) {
        for (String validRegion : REGIONS) {
            if (validRegion.equals(region)) return true;
        }
        return false;
    }

    private boolean isValidModality(String modality) {
        for (String validModality : MODALITIES) {
            if (validModality.equals(modality)) return true;
        }
        return false;
    }
}