package org.pabloDrakense.drakenseDiscordBot.managers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BanlistManager {

    private final DrakenseDiscordBotPlugin plugin;
    private final File banlistFile;
    private final Gson gson;

    public BanlistManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        this.banlistFile = new File(plugin.getDataFolder(), plugin.getConfig().getString("banlist.file", "banlist.json"));
        this.gson = new GsonBuilder().setPrettyPrinting().create();

        if (!banlistFile.exists()) {
            saveBanlist(new ArrayList<>());
        }
    }

    public List<Map<String, Object>> loadBanlist() {
        try (FileReader reader = new FileReader(banlistFile)) {
            Type listType = new TypeToken<ArrayList<Map<String, Object>>>(){}.getType();
            List<Map<String, Object>> banlist = gson.fromJson(reader, listType);
            return banlist != null ? banlist : new ArrayList<>();
        } catch (Exception e) {
            plugin.getLogger().warning("Error al cargar banlist: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public void saveBanlist(List<Map<String, Object>> banlist) {
        try {
            banlistFile.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(banlistFile)) {
                gson.toJson(banlist, writer);
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Error al guardar banlist: " + e.getMessage());
        }
    }

    public void addBan(String usuario, String infraccion, String sancion, String staff, String plataforma, List<String> pruebas) {
        List<Map<String, Object>> banlist = loadBanlist();

        Map<String, Object> ban = new HashMap<>();
        ban.put("usuario", usuario);
        ban.put("infraccion", infraccion);
        ban.put("sancion", sancion);
        ban.put("staff", staff);
        ban.put("plataforma", plataforma);
        ban.put("pruebas", pruebas != null ? pruebas : List.of("Sin pruebas"));
        ban.put("timestamp", System.currentTimeMillis());

        banlist.add(ban);
        saveBanlist(banlist);
    }
}
