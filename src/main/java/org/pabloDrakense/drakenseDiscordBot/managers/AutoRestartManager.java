package org.pabloDrakense.drakenseDiscordBot.managers;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

public class AutoRestartManager {

    private final DrakenseDiscordBotPlugin plugin;
    private BukkitTask checkTask;
    private BukkitTask countdownTask;
    private boolean enabled;
    private boolean restartScheduled;

    private static final ZoneId ARGENTINA_ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    public AutoRestartManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.enabled = plugin.getConfig().getBoolean("auto_restart.enabled", false);
        this.restartScheduled = false;
    }

    public void start() {
        if (enabled) {
            scheduleRestartCheck();
            plugin.getLogger().info("Auto-restart habilitado (1:00 AM ARG)");
        }
    }

    public void stop() {
        if (checkTask != null) {
            checkTask.cancel();
            checkTask = null;
        }
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        plugin.getConfig().set("auto_restart.enabled", enabled);
        plugin.saveConfig();

        if (enabled) {
            start();
        } else {
            stop();
            restartScheduled = false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    private void scheduleRestartCheck() {
        checkTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (restartScheduled) return;

            ZonedDateTime now = ZonedDateTime.now(ARGENTINA_ZONE);
            ZonedDateTime targetTime = now.withHour(1).withMinute(0).withSecond(0).withNano(0);

            if (now.isAfter(targetTime)) {
                targetTime = targetTime.plusDays(1);
            }

            long secondsUntilRestart = ChronoUnit.SECONDS.between(now, targetTime);

            if (secondsUntilRestart <= 300) {
                restartScheduled = true;
                scheduleRestartSequence((int) secondsUntilRestart);
            }
        }, 0L, 20L);
    }

    private void scheduleRestartSequence(int secondsUntilRestart) {
        if (secondsUntilRestart >= 300) {
            scheduleWarning(secondsUntilRestart - 300, "5 minutos");
        }
        if (secondsUntilRestart >= 180) {
            scheduleWarning(secondsUntilRestart - 180, "3 minutos");
        }
        if (secondsUntilRestart >= 60) {
            scheduleWarning(secondsUntilRestart - 60, "1 minuto");
        }
        if (secondsUntilRestart >= 30) {
            scheduleWarning(secondsUntilRestart - 30, "30 segundos");
        }
        if (secondsUntilRestart >= 10) {
            scheduleCountdown(secondsUntilRestart - 10);
        }

        Bukkit.getScheduler().runTaskLater(plugin, this::executeRestart, secondsUntilRestart * 20L);
    }

    private void scheduleWarning(int delay, String timeRemaining) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            String message = "\n" +
                    "§8§m━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                    "§c§l⚠ REINICIO DEL SERVIDOR ⚠\n" +
                    "\n" +
                    "§7El servidor se reiniciara en: §e" + timeRemaining + "\n" +
                    "§7Por favor, guarda tu progreso\n" +
                    "§8§m━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n";

            Bukkit.broadcastMessage(message);

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 0.5f);
            }
        }, delay * 20L);
    }

    private void scheduleCountdown(int delay) {
        for (int i = 10; i > 0; i--) {
            final int seconds = i;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                String message = "§c§l⚠ REINICIO EN " + seconds + " SEGUNDOS ⚠";
                Bukkit.broadcastMessage("");
                Bukkit.broadcastMessage(message);
                Bukkit.broadcastMessage("");

                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1.0f, 2.0f);
                }
            }, (delay + (10 - i)) * 20L);
        }
    }

    private void executeRestart() {
        String finalMessage = "\n" +
                "§8§m━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                "§c§lREINICIANDO SERVIDOR...\n" +
                "\n" +
                "§7Vuelve en unos segundos\n" +
                "§8§m━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n";

        Bukkit.broadcastMessage(finalMessage);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "restart");
        }, 20L);

        restartScheduled = false;
    }
}