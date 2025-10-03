package me.molfordan.strikePracticeExtras.managers;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class BanManager {

    private static Map<UUID, BanEntry> bannedPlayers = new HashMap<>();
    private static File file;
    private static FileConfiguration config;

    public static void init(File dataFolder) {
        file = new File(dataFolder, "bans.yml");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        config = YamlConfiguration.loadConfiguration(file);
        loadBans();
    }

    public static void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void loadBans() {
        bannedPlayers.clear();
        if (!config.contains("bans")) return;

        for (String key : config.getConfigurationSection("bans").getKeys(false)) {
            UUID uuid = UUID.fromString(key);
            String reason = config.getString("bans." + key + ".reason", "No reason");
            long expireAt = config.getLong("bans." + key + ".expireAt", -1);
            bannedPlayers.put(uuid, new BanEntry(reason, expireAt));
        }
    }

    public static void ban(UUID uuid, String reason, long durationMillis) {
        long expireAt = (durationMillis == -1 ? -1 : System.currentTimeMillis() + durationMillis);
        BanEntry entry = new BanEntry(reason, expireAt);
        bannedPlayers.put(uuid, entry);

        config.set("bans." + uuid.toString() + ".reason", reason);
        config.set("bans." + uuid.toString() + ".expireAt", expireAt);
        save();
    }

    public static void unban(UUID uuid) {
        bannedPlayers.remove(uuid);
        config.set("bans." + uuid.toString(), null);
        save();
    }

    public static boolean isBanned(UUID uuid) {
        BanEntry ban = bannedPlayers.get(uuid);
        if (ban == null) return false;

        if (ban.expireAt != -1 && System.currentTimeMillis() > ban.expireAt) {
            unban(uuid); // expired
            return false;
        }
        return true;
    }

    public static String getReason(UUID uuid) {
        BanEntry ban = bannedPlayers.get(uuid);
        return ban != null ? ban.reason : null;
    }

    public static long getExpireAt(UUID uuid) {
        BanEntry ban = bannedPlayers.get(uuid);
        return ban != null ? ban.expireAt : -1;
    }

    public static long getRemainingDuration(UUID uuid) {
        BanEntry ban = bannedPlayers.get(uuid);
        if (ban == null) return -1;
        if (ban.expireAt == -1) return -1; // permanent
        return ban.expireAt - System.currentTimeMillis();
    }

    private static class BanEntry {
        private final String reason;
        private final long expireAt;

        private BanEntry(String reason, long expireAt) {
            this.reason = reason;
            this.expireAt = expireAt;
        }
    }
}
