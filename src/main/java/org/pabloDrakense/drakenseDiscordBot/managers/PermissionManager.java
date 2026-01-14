package org.pabloDrakense.drakenseDiscordBot.managers;

import org.pabloDrakense.drakenseDiscordBot.DrakenseDiscordBotPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import net.dv8tion.jda.api.entities.Member;

import java.io.File;
import java.io.IOException;
import java.util.*;


public class PermissionManager {

    private final DrakenseDiscordBotPlugin plugin;
    private File permissionsFile;
    private FileConfiguration permissionsConfig;


    private final Map<String, Set<Long>> commandUserPermissions = new HashMap<>();
    private final Map<String, Set<Long>> commandRolePermissions = new HashMap<>();

    public PermissionManager(DrakenseDiscordBotPlugin plugin) {
        this.plugin = plugin;
        loadPermissions();
    }


    public void loadPermissions() {
        permissionsFile = new File(plugin.getDataFolder(), "permissions.yml");

        if (!permissionsFile.exists()) {
            try {
                permissionsFile.createNewFile();
                plugin.getLogger().info("Archivo permissions.yml creado");
            } catch (IOException e) {
                plugin.getLogger().severe("Error al crear permissions.yml: " + e.getMessage());
                return;
            }
        }

        permissionsConfig = YamlConfiguration.loadConfiguration(permissionsFile);

        commandUserPermissions.clear();
        commandRolePermissions.clear();

        if (permissionsConfig.contains("users")) {
            for (String command : permissionsConfig.getConfigurationSection("users").getKeys(false)) {
                List<Long> userIds = permissionsConfig.getLongList("users." + command);
                commandUserPermissions.put(command, new HashSet<>(userIds));
            }
        }

        if (permissionsConfig.contains("roles")) {
            for (String command : permissionsConfig.getConfigurationSection("roles").getKeys(false)) {
                List<Long> roleIds = permissionsConfig.getLongList("roles." + command);
                commandRolePermissions.put(command, new HashSet<>(roleIds));
            }
        }

        plugin.getLogger().info("Permisos cargados: " +
                commandUserPermissions.size() + " comandos con permisos de usuario, " +
                commandRolePermissions.size() + " comandos con permisos de rol");
    }


    private void savePermissions() {
        for (Map.Entry<String, Set<Long>> entry : commandUserPermissions.entrySet()) {
            permissionsConfig.set("users." + entry.getKey(), new ArrayList<>(entry.getValue()));
        }

        for (Map.Entry<String, Set<Long>> entry : commandRolePermissions.entrySet()) {
            permissionsConfig.set("roles." + entry.getKey(), new ArrayList<>(entry.getValue()));
        }

        try {
            permissionsConfig.save(permissionsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Error al guardar permissions.yml: " + e.getMessage());
        }
    }


    public boolean hasPermission(Member member, String command) {
        if (member == null) return false;

        if (member.hasPermission(net.dv8tion.jda.api.Permission.ADMINISTRATOR)) {
            return true;
        }

        Set<Long> allowedUsers = commandUserPermissions.get(command);
        if (allowedUsers != null && allowedUsers.contains(member.getIdLong())) {
            return true;
        }

        Set<Long> allowedRoles = commandRolePermissions.get(command);
        if (allowedRoles != null) {
            for (var role : member.getRoles()) {
                if (allowedRoles.contains(role.getIdLong())) {
                    return true;
                }
            }
        }

        return false;
    }


    public boolean addUserPermission(String command, long userId) {
        commandUserPermissions.computeIfAbsent(command, k -> new HashSet<>()).add(userId);
        savePermissions();
        return true;
    }


    public boolean removeUserPermission(String command, long userId) {
        Set<Long> users = commandUserPermissions.get(command);
        if (users != null) {
            boolean removed = users.remove(userId);
            if (users.isEmpty()) {
                commandUserPermissions.remove(command);
            }
            savePermissions();
            return removed;
        }
        return false;
    }


    public boolean addRolePermission(String command, long roleId) {
        commandRolePermissions.computeIfAbsent(command, k -> new HashSet<>()).add(roleId);
        savePermissions();
        return true;
    }


    public boolean removeRolePermission(String command, long roleId) {
        Set<Long> roles = commandRolePermissions.get(command);
        if (roles != null) {
            boolean removed = roles.remove(roleId);
            if (roles.isEmpty()) {
                commandRolePermissions.remove(command);
            }
            savePermissions();
            return removed;
        }
        return false;
    }


    public Set<Long> getUserPermissions(String command) {
        return new HashSet<>(commandUserPermissions.getOrDefault(command, Collections.emptySet()));
    }


    public Set<Long> getRolePermissions(String command) {
        return new HashSet<>(commandRolePermissions.getOrDefault(command, Collections.emptySet()));
    }


    public Set<String> getCommandsWithPermissions() {
        Set<String> commands = new HashSet<>();
        commands.addAll(commandUserPermissions.keySet());
        commands.addAll(commandRolePermissions.keySet());
        return commands;
    }


    public void clearCommandPermissions(String command) {
        commandUserPermissions.remove(command);
        commandRolePermissions.remove(command);
        savePermissions();
    }
}