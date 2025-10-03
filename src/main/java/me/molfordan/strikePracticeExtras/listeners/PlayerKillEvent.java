package me.molfordan.strikePracticeExtras.listeners;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.events.PlayerStartSpectatingEvent;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.party.partyfights.PartyFight;
import me.molfordan.strikePracticeExtras.StrikePracticeExtras;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerKillEvent implements Listener {

    private final Map<UUID, EntityDamageEvent.DamageCause> lastDamageCause = new HashMap<>();
    private final Map<UUID, String> lastAttacker = new HashMap<>();

    // Track cause
    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Player player = (Player) event.getEntity();
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (!(isFighting(fight))) return;

        Duel duel = (Duel) fight;
        if (!duel.getKit().getName().equalsIgnoreCase("bedfight") && !duel.getKit().getName().equalsIgnoreCase("fireballfight") && !duel.getKit().getName().equalsIgnoreCase("topfight")) return;

        lastDamageCause.put(player.getUniqueId(), event.getCause());
    }

    @EventHandler
    public void onVoid(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Player player = (Player) event.getEntity();
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (!(isFighting(fight))) return;

        Duel duel = (Duel) fight;
        if (!duel.getKit().getName().equalsIgnoreCase("bedfight") && !duel.getKit().getName().equalsIgnoreCase("fireballfight") && !duel.getKit().getName().equalsIgnoreCase("topfight")) return;

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            player.setHealth(0);
        }
    }

    // Track attacker
    @EventHandler
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Player victim = (Player) event.getEntity();

        Fight fight = StrikePractice.getAPI().getFight(victim);
        if (!(isFighting(fight))) return;

        Duel duel = (Duel) fight;
        if (!duel.getKit().getName().equalsIgnoreCase("bedfight") && !duel.getKit().getName().equalsIgnoreCase("fireballfight") && !duel.getKit().getName().equalsIgnoreCase("topfight")) return;

        if (event.getDamager() instanceof Player) {
            Player damager = (Player) event.getDamager();
            lastAttacker.put(victim.getUniqueId(), damager.getName());
        } else if (event.getDamager() instanceof Projectile) {
            Projectile proj = (Projectile) event.getDamager();
            if (proj.getShooter() instanceof Player) {
                lastAttacker.put(victim.getUniqueId(), ((Player) proj.getShooter()).getName());
            }
        }
    }

    // Death event
    @EventHandler
    public void onSpectating(PlayerStartSpectatingEvent event) {
        Fight fight = event.getFight();
        if (!(isFighting(fight))) return;

        Duel duel = (Duel) fight;
        String kitName = duel.getKit().getName().toLowerCase();
        if (!kitName.equals("bedfight") && !kitName.equals("fireballfight") && !kitName.equals("topfight")) return;

        Player player = event.getPlayer();

        // Robust participant check: compare both name and UUID string (covers different Duel impls)
        String p1Raw = String.valueOf(duel.getP1()); // could be name or uuid-string
        String p2Raw = String.valueOf(duel.getP2());
        String playerName = player.getName();
        String playerUuidStr = player.getUniqueId().toString();

        boolean isParticipant =
                playerName.equalsIgnoreCase(p1Raw) ||
                        playerName.equalsIgnoreCase(p2Raw) ||
                        playerUuidStr.equalsIgnoreCase(p1Raw) ||
                        playerUuidStr.equalsIgnoreCase(p2Raw);

        if (!isParticipant) {
            // Player starting spectating is NOT one of the duel participants -> ignore
            return;
        }

        // Now `player` is definitely one of duel participants (the dead one becoming spectator)
        EntityDamageEvent.DamageCause cause = lastDamageCause.getOrDefault(player.getUniqueId(),
                EntityDamageEvent.DamageCause.CUSTOM);
        String attackerName = lastAttacker.get(player.getUniqueId());

        String playerColoredName = getColoredName(duel, player.getName());
        String attackerColoredName = (attackerName != null ? getColoredName(duel, attackerName) : "§7unknown");

        String deathMessage;
        switch (cause) {
            case VOID:
                if (attackerName != null) {
                    deathMessage = playerColoredName + " §7was knocked into the void by " + attackerColoredName + "§7!";

                } else {
                    deathMessage = playerColoredName + " §7fell into the void!";

                }
                break;
            case ENTITY_ATTACK:
                if (attackerName != null) {
                    deathMessage = playerColoredName + " §7was slain by " + attackerColoredName + "§7!";
                } else {
                    deathMessage = playerColoredName + " §7was slain!";
                }
                break;
            default:
                deathMessage = playerColoredName + " §7died!";
                break;
        }

        sendToBoth(duel, deathMessage);

        // Play sound for both players
        Player p1 = Bukkit.getPlayer(duel.getP1());
        Player p2 = Bukkit.getPlayer(duel.getP2());
        if (p1 != null) p1.playSound(p1.getLocation(), Sound.ORB_PICKUP, 1.0f, 2.0f);
        if (p2 != null) p2.playSound(p2.getLocation(), Sound.ORB_PICKUP, 1.0f, 2.0f);

        // cleanup
        lastDamageCause.remove(player.getUniqueId());
        lastAttacker.remove(player.getUniqueId());

        if (duel.hasEnded()) return;

        // Respawn countdown (only shown to the dead participant)
        new BukkitRunnable() {
            int left = 3;
            @Override
            public void run() {
                if (left > 0) {
                    sendTitle(player, "§cYOU DIED!", "§7Respawning in §e" + left + "§7...", 5, 20, 5);
                    left--;
                } else {
                    sendTitle(player, "", "", 0, 1, 0);
                    cancel();
                }
            }
        }.runTaskTimer(StrikePractice.getInstance(), 20L, 20L);
    }


    @EventHandler
    public void onDuelEnd(DuelEndEvent event) {
        Fight fight = event.getFight();

        if (isFighting(fight)) {


            Duel duel = (Duel) fight;

            // Clear tracking for both players
            Player p1 = Bukkit.getPlayer(duel.getP1());
            Player p2 = Bukkit.getPlayer(duel.getP2());

            if (p1 != null) {
                lastDamageCause.remove(p1.getUniqueId());
                lastAttacker.remove(p1.getUniqueId());
            }
            if (p2 != null) {
                lastDamageCause.remove(p2.getUniqueId());
                lastAttacker.remove(p2.getUniqueId());
            }
        }
    }

    private String getColoredName(Duel duel, String name) {
        if (name.equalsIgnoreCase(duel.getP1())) {
            return "§9" + name; // Blue
        } else if (name.equalsIgnoreCase(duel.getP2())) {
            return "§c" + name; // Red
        }
        return "§f" + name; // Fallback white
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(player);

        if (isFighting(fight)) {
            Duel duel = (Duel) fight;
            if (!duel.getKit().getName().equalsIgnoreCase("bedfight") && !duel.getKit().getName().equalsIgnoreCase("fireballfight") && !duel.getKit().getName().equalsIgnoreCase("topfight")) {
                sendToBoth(duel, getColoredName(duel, player.getName()) + " §7has forfeited!");
            }
        }
    }

    private void sendToBoth(Duel duel, String message) {
        Player p1 = Bukkit.getPlayer(duel.getP1());
        Player p2 = Bukkit.getPlayer(duel.getP2());
        if (p1 != null) p1.sendMessage(message);
        if (p2 != null) p2.sendMessage(message);
    }

    private void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        try {
            String version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
            Class<?> craftPlayerClass = Class.forName("org.bukkit.craftbukkit." + version + ".entity.CraftPlayer");
            Object craftPlayer = craftPlayerClass.cast(player);
            Object handle = craftPlayer.getClass().getMethod("getHandle").invoke(craftPlayer);
            Object connection = handle.getClass().getField("playerConnection").get(handle);

            Class<?> chatSerializer = Class.forName("net.minecraft.server." + version + ".IChatBaseComponent$ChatSerializer");
            Method aMethod = chatSerializer.getMethod("a", String.class);
            String t = ChatColor.translateAlternateColorCodes('&', title);
            String s = ChatColor.translateAlternateColorCodes('&', subtitle);
            Object titleComponent = aMethod.invoke(null, "{\"text\":\"" + escapeJson(t) + "\"}");
            Object subComponent = aMethod.invoke(null, "{\"text\":\"" + escapeJson(s) + "\"}");

            Class<?> packetTitleClass = Class.forName("net.minecraft.server." + version + ".PacketPlayOutTitle");
            Class<?> enumAction = Class.forName("net.minecraft.server." + version + ".PacketPlayOutTitle$EnumTitleAction");
            Class<?> iChatClass = Class.forName("net.minecraft.server." + version + ".IChatBaseComponent");

            Constructor<?> timesConstructor = packetTitleClass.getConstructor(enumAction, iChatClass, int.class, int.class, int.class);
            Object timesPacket = timesConstructor.newInstance(
                    Enum.valueOf((Class<Enum>) enumAction, "TIMES"), titleComponent, fadeIn, stay, fadeOut);

            Constructor<?> titleConstructor = packetTitleClass.getConstructor(enumAction, iChatClass);
            Object titlePacket = titleConstructor.newInstance(Enum.valueOf((Class<Enum>) enumAction, "TITLE"), titleComponent);
            Object subPacket = titleConstructor.newInstance(Enum.valueOf((Class<Enum>) enumAction, "SUBTITLE"), subComponent);

            Method sendPacket = connection.getClass().getMethod("sendPacket", Class.forName("net.minecraft.server." + version + ".Packet"));
            sendPacket.invoke(connection, timesPacket);
            sendPacket.invoke(connection, titlePacket);
            sendPacket.invoke(connection, subPacket);

        } catch (Exception ex) {
            player.sendMessage(title + " " + subtitle);
        }
    }

    private static boolean isFighting(Fight fight) {
        return fight instanceof Duel;
    }

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
