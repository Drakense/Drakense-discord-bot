package org.pabloDrakense.drakenseDiscordBot.managers;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.UUID;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TagManager {

    private final DrakenseDiscordBotPlugin plugin;

    private static final Map<String, String> MODALITY_CODES = new HashMap<>();

    private static final Map<Pattern, String> TIER_PATTERNS = new HashMap<>();

    private static final String[] TIERS = {
            "lt5", "lt4", "lt3", "lt2", "lt1",
            "ht5", "ht4", "ht3", "ht2", "ht1"
    };


    static {
        MODALITY_CODES.put("CrystalPvP", "v");
        MODALITY_CODES.put("Sword", "sword");
        MODALITY_CODES.put("MacePvP", "mace");
        MODALITY_CODES.put("AxePvP", "axe");
        MODALITY_CODES.put("NethPot", "neth");
        MODALITY_CODES.put("DiamondPot", "diamond");

        TIER_PATTERNS.put(Pattern.compile("LT5[\\s|│]*"), "lt5");
        TIER_PATTERNS.put(Pattern.compile("LT4[\\s|│]*"), "lt4");
        TIER_PATTERNS.put(Pattern.compile("LT3[\\s|│]*"), "lt3");
        TIER_PATTERNS.put(Pattern.compile("LT2[\\s|│]*"), "lt2");
        TIER_PATTERNS.put(Pattern.compile("LT1[\\s|│]*"), "lt1");
        TIER_PATTERNS.put(Pattern.compile("HT5[\\s|│]*"), "ht5");
        TIER_PATTERNS.put(Pattern.compile("HT4[\\s|│]*"), "ht4");
        TIER_PATTERNS.put(Pattern.compile("HT3[\\s|│]*"), "ht3");
        TIER_PATTERNS.put(Pattern.compile("HT2[\\s|│]*"), "ht2");
        TIER_PATTERNS.put(Pattern.compile("HT1[\\s|│]*"), "ht1");
    }

    public TagManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
    }

    public CompletableFuture<Boolean> assignTag(String playerName, String modalityName, String tierRoleName) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String modalityCode = MODALITY_CODES.get(modalityName);
                if (modalityCode == null) {
                    plugin.getLogger().warning("Modalidad desconocida: " + modalityName);
                    return false;
                }

                String tierCode = extractTier(tierRoleName);
                if (tierCode == null) {
                    plugin.getLogger().warning("No se pudo extraer tier de: " + tierRoleName);
                    return false;
                }

                String finalTag = modalityCode + tierCode;

                if (plugin.getConfig().getBoolean("tags.remove_old_tags", true)) {
                    removeOldTagsFromModality(playerName, modalityCode);
                }

                Bukkit.getScheduler().runTask(plugin, () -> {
                    Bukkit.dispatchCommand(
                            Bukkit.getConsoleSender(),
                            "tags grant " + playerName + " " + finalTag
                    );

                    Bukkit.dispatchCommand(
                            Bukkit.getConsoleSender(),
                            "tags setother " + playerName + " " + finalTag
                    );
                });

                plugin.getLogger().info(
                        "Tag final aplicado: " + finalTag + " -> " + playerName
                );

                return true;

            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "Error asignando tag por comandos", e);
                return false;
            }
        });
    }



    private String extractTier(String roleName) {
        for (Map.Entry<Pattern, String> entry : TIER_PATTERNS.entrySet()) {
            Matcher matcher = entry.getKey().matcher(roleName);
            if (matcher.find()) {
                return entry.getValue();
            }
        }
        return null;
    }

    private boolean assignTagUsingCommands(String playerName, String tag) {
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                Bukkit.dispatchCommand(
                        Bukkit.getConsoleSender(),
                        "tags grant " + playerName + " " + tag
                );

                Bukkit.dispatchCommand(
                        Bukkit.getConsoleSender(),
                        "tags setother " + playerName + " " + tag
                );
            });

            plugin.getLogger().info("Tag aplicado por comandos: " + tag + " -> " + playerName);
            return true;

        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Error ejecutando comandos tags", e);
            return false;
        }
    }


    private void notifyPlayer(String playerName, String permission) {
        Player player = Bukkit.getPlayerExact(playerName);
        if (player != null && player.isOnline()) {
            String tagName = permission.replace("crosstags.tag.", "");
            player.sendMessage("§a§l✓ §aNuevo tag desbloqueado: §e" + tagName);
            player.sendMessage("§7Usa §f/tags §7para equiparlo");
        }
    }

    private void removeOldTagsFromModality(String playerName, String modalityCode) {

        Bukkit.getScheduler().runTask(plugin, () -> {
            for (String tier : TIERS) {
                String tag = modalityCode + tier;

                Bukkit.dispatchCommand(
                        Bukkit.getConsoleSender(),
                        "tags revoke " + playerName + " " + tag
                );
            }

            plugin.getLogger().info(
                    "Tags antiguos removidos (" + modalityCode + ") para " + playerName
            );
        });
    }

    public String getModalityCode(String modalityName) {
        return MODALITY_CODES.get(modalityName);
    }

    public Map<String, String> getAllModalities() {
        return new HashMap<>(MODALITY_CODES);
    }
}