package org.pabloDrakense.drakenseDiscordBot.managers;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class TesterStatsManager {

    private final DrakenseDiscordBotPlugin plugin;
    private File statsFile;
    private FileConfiguration statsConfig;

    public TesterStatsManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        loadStats();
    }

    private void loadStats() {
        statsFile = new File(plugin.getDataFolder(), "tester_stats.yml");

        if (!statsFile.exists()) {
            try {
                statsFile.createNewFile();
                plugin.getLogger().info("Archivo tester_stats.yml creado");
            } catch (IOException e) {
                plugin.getLogger().severe("Error al crear tester_stats.yml: " + e.getMessage());
                return;
            }
        }

        statsConfig = YamlConfiguration.loadConfiguration(statsFile);
        plugin.getLogger().info("Estadísticas de testers cargadas");
    }


    public void incrementTestCount(String testerId, String testerName) {
        String path = "testers." + testerId;

        int currentCount = statsConfig.getInt(path + ".count", 0);
        statsConfig.set(path + ".count", currentCount + 1);
        statsConfig.set(path + ".name", testerName);
        statsConfig.set(path + ".last_test", System.currentTimeMillis());

        saveStats();

        plugin.getLogger().info(String.format(
                "Tester %s ahora tiene %d tests realizados",
                testerName, currentCount + 1
        ));
    }


    public int getTestCount(String testerId) {
        return statsConfig.getInt("testers." + testerId + ".count", 0);
    }


    public TesterStats getTesterStats(String testerId) {
        String path = "testers." + testerId;

        if (!statsConfig.contains(path)) {
            return null;
        }

        String name = statsConfig.getString(path + ".name", "Desconocido");
        int count = statsConfig.getInt(path + ".count", 0);
        long lastTest = statsConfig.getLong(path + ".last_test", 0);

        return new TesterStats(testerId, name, count, lastTest);
    }


    public List<TesterStats> getTopTesters(int limit) {
        List<TesterStats> allTesters = new ArrayList<>();

        if (statsConfig.contains("testers")) {
            for (String testerId : statsConfig.getConfigurationSection("testers").getKeys(false)) {
                TesterStats stats = getTesterStats(testerId);
                if (stats != null) {
                    allTesters.add(stats);
                }
            }
        }

        return allTesters.stream()
                .sorted((a, b) -> Integer.compare(b.getCount(), a.getCount()))
                .limit(limit)
                .collect(Collectors.toList());
    }


    public Map<String, TesterStats> getAllTesters() {
        Map<String, TesterStats> testers = new HashMap<>();

        if (statsConfig.contains("testers")) {
            for (String testerId : statsConfig.getConfigurationSection("testers").getKeys(false)) {
                TesterStats stats = getTesterStats(testerId);
                if (stats != null) {
                    testers.put(testerId, stats);
                }
            }
        }

        return testers;
    }


    public boolean resetTester(String testerId) {
        if (statsConfig.contains("testers." + testerId)) {
            statsConfig.set("testers." + testerId, null);
            saveStats();
            plugin.getLogger().info("Estadísticas reseteadas para tester: " + testerId);
            return true;
        }
        return false;
    }


    public void resetAll() {
        statsConfig.set("testers", null);
        saveStats();
        plugin.getLogger().info("Todas las estadísticas han sido reseteadas");
    }

    private void saveStats() {
        try {
            statsConfig.save(statsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Error al guardar tester_stats.yml: " + e.getMessage());
        }
    }

    public void reload() {
        loadStats();
    }


    public static class TesterStats {
        private final String testerId;
        private final String name;
        private final int count;
        private final long lastTest;

        public TesterStats(String testerId, String name, int count, long lastTest) {
            this.testerId = testerId;
            this.name = name;
            this.count = count;
            this.lastTest = lastTest;
        }

        public String getTesterId() {
            return testerId;
        }

        public String getName() {
            return name;
        }

        public int getCount() {
            return count;
        }

        public long getLastTest() {
            return lastTest;
        }

        public String getFormattedLastTest() {
            if (lastTest == 0) return "Nunca";

            long diff = System.currentTimeMillis() - lastTest;
            long hours = diff / (1000 * 60 * 60);
            long days = hours / 24;

            if (days > 0) {
                return "Hace " + days + " día" + (days != 1 ? "s" : "");
            } else if (hours > 0) {
                return "Hace " + hours + " hora" + (hours != 1 ? "s" : "");
            } else {
                return "Hace menos de 1 hora";
            }
        }
    }
}