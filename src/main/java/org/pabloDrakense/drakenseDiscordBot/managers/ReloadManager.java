package org.pabloDrakense.drakenseDiscordBot.managers;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.bukkit.Bukkit;
import net.dv8tion.jda.api.JDA;

import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class ReloadManager {

    private final DrakenseDiscordBotPlugin plugin;
    private volatile boolean isReloading = false;

    public ReloadManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
    }

    public CompletableFuture<ReloadResult> reloadPlugin() {
        if (isReloading) {
            return CompletableFuture.completedFuture(
                    new ReloadResult(false, "Ya hay una recarga en progreso")
            );
        }

        isReloading = true;
        CompletableFuture<ReloadResult> future = new CompletableFuture<>();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                plugin.getLogger().info("═══════════════════════════════════");
                plugin.getLogger().info("  INICIANDO RECARGA DEL PLUGIN");
                plugin.getLogger().info("═══════════════════════════════════");

                ReloadResult result = new ReloadResult(true, "Recarga completada exitosamente");

                if (!reloadConfig(result)) {
                    future.complete(result);
                    isReloading = false;
                    return;
                }

                if (!reloadPermissions(result)) {
                    future.complete(result);
                    isReloading = false;
                    return;
                }

                updateDiscordCommands(result, future);

            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "Error critico durante la recarga", e);
                future.complete(new ReloadResult(false, "Error critico: " + e.getMessage()));
                isReloading = false;
            }
        });

        return future;
    }

    private boolean reloadConfig(ReloadResult result) {
        try {
            plugin.getLogger().info("→ Recargando configuracion...");

            plugin.reloadConfig();

            plugin.getLogger().info("Configuracion recargada");
            result.addStep("Configuracion", true, null);
            return true;

        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Error al recargar configuracion", e);
            result.addStep("Configuracion", false, e.getMessage());
            result.success = false;
            result.message = "Error al recargar configuracion";
            return false;
        }
    }

    private boolean reloadPermissions(ReloadResult result) {
        try {
            plugin.getLogger().info("→ Recargando permisos...");

            if (plugin.getPermissionManager() != null) {
                plugin.getPermissionManager().loadPermissions();
                plugin.getLogger().info("Permisos recargados");
                result.addStep("Permisos", true, null);
            } else {
                plugin.getLogger().warning("PermissionManager no disponible");
                result.addStep("Permisos", false, "Manager no disponible");
            }

            return true;

        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Error al recargar permisos (no critico)", e);
            result.addStep("Permisos", false, e.getMessage());
            return true;
        }
    }

    private void updateDiscordCommands(ReloadResult result, CompletableFuture<ReloadResult> future) {
        try {
            plugin.getLogger().info("→ Verificando estado de Discord...");

            JDA jda = plugin.getDiscordBot() != null ? plugin.getDiscordBot().getJda() : null;

            if (jda == null) {
                plugin.getLogger().warning("JDA no disponible, omitiendo actualizacion de comandos");
                result.addStep("Comandos Discord", false, "JDA no disponible");
                result.warnings.add("Los comandos de Discord no se actualizaron");
                finalizeReload(result, future);
                return;
            }

            if (jda.getStatus() != JDA.Status.CONNECTED) {
                plugin.getLogger().warning("Bot de Discord no conectado (status: " + jda.getStatus() + ")");
                result.addStep("Comandos Discord", false, "Bot no conectado");
                result.warnings.add("Bot no conectado, comandos no actualizados");
                finalizeReload(result, future);
                return;
            }

            plugin.getLogger().info("Bot conectado, comandos se mantienen activos");
            result.addStep("Comandos Discord", true, null);
            finalizeReload(result, future);

        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Excepcion al verificar comandos", e);
            result.addStep("Comandos Discord", false, e.getMessage());
            result.warnings.add("Error al verificar comandos: " + e.getMessage());
            finalizeReload(result, future);
        }
    }

    private void finalizeReload(ReloadResult result, CompletableFuture<ReloadResult> future) {
        plugin.getLogger().info("═══════════════════════════════════");
        if (result.success) {
            plugin.getLogger().info("  RECARGA COMPLETADA");
            if (!result.warnings.isEmpty()) {
                plugin.getLogger().info("  Con " + result.warnings.size() + " advertencia(s)");
            }
        } else {
            plugin.getLogger().info("  RECARGA FALLIDA");
        }
        plugin.getLogger().info("═══════════════════════════════════");

        isReloading = false;
        future.complete(result);
    }

    public String getStatus() {
        StringBuilder status = new StringBuilder();

        status.append("**Estado del Plugin:**\n");

        status.append("Recargando: ").append(isReloading ? "Si" : "No").append("\n");

        if (plugin.getDiscordBot() != null && plugin.getDiscordBot().getJda() != null) {
            JDA jda = plugin.getDiscordBot().getJda();
            status.append("Bot Discord: Conectado (").append(jda.getStatus()).append(")\n");
            status.append("Ping: ").append(jda.getGatewayPing()).append("ms\n");
            status.append("Servidores: ").append(jda.getGuilds().size()).append("\n");
        } else {
            status.append("Bot Discord: No disponible\n");
        }

        status.append("Permission Manager: ")
                .append(plugin.getPermissionManager() != null ? "Activo" : "Inactivo").append("\n");
        status.append("Tag Manager: ")
                .append(plugin.getTagManager() != null ? "Activo" : "Inactivo").append("\n");
        status.append("Banlist Manager: ")
                .append(plugin.getBanlistManager() != null ? "Activo" : "Inactivo").append("\n");

        return status.toString();
    }

    public static class ReloadResult {
        public boolean success;
        public String message;
        public final java.util.List<String> warnings = new java.util.ArrayList<>();
        public final java.util.Map<String, StepResult> steps = new java.util.LinkedHashMap<>();

        public ReloadResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public void addStep(String name, boolean success, String error) {
            steps.put(name, new StepResult(success, error));
        }

        public String getDetailedReport() {
            StringBuilder report = new StringBuilder();
            report.append("**Resultado de la Recarga:**\n\n");

            for (java.util.Map.Entry<String, StepResult> entry : steps.entrySet()) {
                StepResult step = entry.getValue();
                report.append(step.success ? "✅" : "❌")
                        .append(" ")
                        .append(entry.getKey());

                if (!step.success && step.error != null) {
                    report.append(" - Error: `").append(step.error).append("`");
                }
                report.append("\n");
            }

            if (!warnings.isEmpty()) {
                report.append("\n⚠️ **Advertencias:**\n");
                for (String warning : warnings) {
                    report.append(warning).append("\n");
                }
            }

            report.append("\n").append(success ? "✅" : "❌")
                    .append(" **").append(message).append("**");

            return report.toString();
        }

        public static class StepResult {
            public final boolean success;
            public final String error;

            public StepResult(boolean success, String error) {
                this.success = success;
                this.error = error;
            }
        }
    }

    public boolean isReloading() {
        return isReloading;
    }
}