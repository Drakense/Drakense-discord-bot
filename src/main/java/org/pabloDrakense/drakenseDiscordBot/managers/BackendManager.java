package org.pabloDrakense.drakenseDiscordBot.managers;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public class BackendManager {

    private final DrakenseDiscordBotPlugin plugin;
    private final Gson gson;
    private final String backendUrl;
    private final String apiKey;

    public BackendManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.gson = new Gson();
        this.backendUrl = plugin.getConfig().getString("backend.url", "");
        this.apiKey = plugin.getConfig().getString("backend.api_key", "");
    }

    public boolean sendTestResult(String testerName, String testerId,
                                  String testedUserName, String testedUserId,
                                  String mcNick, String modality, String tier, String region) {
        try {
            Map<String, Object> data = new HashMap<>();

            data.put("tester_name", testerName);
            data.put("tester_discord_id", testerId);

            data.put("tested_user_name", testedUserName);
            data.put("tested_discord_id", testedUserId);
            data.put("minecraft_username", mcNick);

            data.put("modality", modality);
            data.put("tier", tier);
            data.put("region", region);

            data.put("timestamp", Instant.now().toString());
            data.put("server", plugin.getServer().getName());

            String jsonData = gson.toJson(data);

            if (plugin.getConfig().getBoolean("backend.debug", false)) {
                plugin.getLogger().info("ENVIANDO AL BACKEND");
                plugin.getLogger().info("URL: " + backendUrl);
                plugin.getLogger().info("Data: " + jsonData);
            }

            URL url = new URL(backendUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();

            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("User-Agent", "DrakenseBot/1.0");

            if (!apiKey.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            }

            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonData.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();

            if (responseCode >= 200 && responseCode < 300) {
                plugin.getLogger().info("Backend responde: " + responseCode);
                return true;
            } else {
                plugin.getLogger().warning("Backend falla: " + responseCode);
                return false;
            }

        } catch (Exception e) {
            plugin.getLogger().severe("Error enviando al backend: " + e.getMessage());
            if (plugin.getConfig().getBoolean("backend.debug", false)) {
                e.printStackTrace();
            }
            return false;
        }
    }

    public boolean testConnection() {
        try {
            String healthUrl = backendUrl.replace("/api/tests", "/health");
            URL url = new URL(healthUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);

            int responseCode = conn.getResponseCode();
            return responseCode == 200;
        } catch (Exception e) {
            plugin.getLogger().warning("Backend no disponible: " + e.getMessage());
            return false;
        }
    }
}