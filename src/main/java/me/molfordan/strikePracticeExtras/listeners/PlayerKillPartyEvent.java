package me.molfordan.strikePracticeExtras.listeners;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.PlayerStartSpectatingEvent;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.party.Party;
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
import java.util.*;

public class PlayerKillPartyEvent implements Listener {

    private final Map<UUID, EntityDamageEvent.DamageCause> lastDamageCause = new HashMap<>();
    private final Map<UUID, String> lastAttacker = new HashMap<>();

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (!isSupportedFight(fight) || !isRelevantKit(fight)) return;

        lastDamageCause.put(player.getUniqueId(), event.getCause());
    }

    @EventHandler
    public void onVoidDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (!isSupportedFight(fight) || !isRelevantKit(fight)) return;

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            player.setHealth(0);
        }
    }

    @EventHandler
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player victim = (Player) event.getEntity();
        Fight fight = StrikePractice.getAPI().getFight(victim);
        if (!isSupportedFight(fight) || !isRelevantKit(fight)) return;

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

    @EventHandler
    public void onSpectating(PlayerStartSpectatingEvent event) {
        Fight fight = event.getFight();
        if (!isSupportedFight(fight) || !isRelevantKit(fight)) return;

        Player player = event.getPlayer();
        if (!isParticipant(fight, player)) return;

        EntityDamageEvent.DamageCause cause = lastDamageCause.getOrDefault(player.getUniqueId(), EntityDamageEvent.DamageCause.CUSTOM);
        String attackerName = lastAttacker.get(player.getUniqueId());

        String playerColored = getColoredName(fight, player);
        String attackerColored = (attackerName != null) ? getColoredName(fight, attackerName) : "§7unknown";

        String deathMessage;
        switch (cause) {
            case VOID:
                deathMessage = (attackerName != null)
                        ? playerColored + " §7was knocked into the void by " + attackerColored + "§7!"
                        : playerColored + " §7fell into the void!";
                break;
            case ENTITY_ATTACK:
                deathMessage = (attackerName != null)
                        ? playerColored + " §7was slain by " + attackerColored + "§7!"
                        : playerColored + " §7was slain!";
                break;
            default:
                deathMessage = playerColored + " §7died!";
                break;
        }

        for (Player p : getAllPlayers(fight)) {
            p.sendMessage(deathMessage);
            p.playSound(p.getLocation(), Sound.ORB_PICKUP, 1.0f, 2.0f);
        }

        lastDamageCause.remove(player.getUniqueId());
        lastAttacker.remove(player.getUniqueId());

        if (fight.hasEnded()) return;

        // Respawn countdown
        new BukkitRunnable() {
            int timeLeft = 3;
            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancel();
                    return;
                }
                if (timeLeft > 0) {
                    sendTitle(player, "§cYOU DIED!", "§7Respawning in §e" + timeLeft + "§7...", 5, 20, 5);
                    timeLeft--;
                } else {
                    sendTitle(player, "", "", 0, 1, 0);
                    cancel();
                }
            }
        }.runTaskTimer(StrikePractice.getInstance(), 20L, 20L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (isSupportedFight(fight) && isRelevantKit(fight)) {
            for (Player p : getAllPlayers(fight)) {
                p.sendMessage(getColoredName(fight, player) + " §7has left the game!");
            }
        }
    }

    private boolean isSupportedFight(Fight fight) {
        return fight instanceof PartySplit || fight instanceof PartyVsParty;
    }

    private boolean isRelevantKit(Fight fight) {
        String kitName = fight.getKit().getName().toLowerCase();
        return kitName.equals("bedfight") || kitName.equals("fireballfight") || kitName.equals("topfight");
    }

    private boolean isParticipant(Fight fight, Player player) {
        return getAllPlayers(fight).contains(player);
    }

    private String getColoredName(Fight fight, Player player) {
        if (player == null) return ChatColor.WHITE + "null";
        if (fight instanceof PartySplit) {
            PartySplit ps = (PartySplit) fight;
            String playerName = player.getName();

            if (ps.getTeam1().contains(playerName)) {
                return ChatColor.BLUE + player.getName();
            }
            if (ps.getTeam2().contains(playerName)) {
                return ChatColor.RED + player.getName();
            }
        } else if (fight instanceof PartyVsParty) {
            PartyVsParty pvp = (PartyVsParty) fight;
            if (pvp.getParty1().getPlayers().contains(player)) {
                return ChatColor.BLUE + player.getName();
            }
            if (pvp.getParty2().getPlayers().contains(player)) {
                return ChatColor.RED + player.getName();
            }
        }
        return ChatColor.WHITE + player.getName();
    }

    private String getColoredName(Fight fight, String playerName) {
        Player player = Bukkit.getPlayerExact(playerName);
        if (player != null) {
            return getColoredName(fight, player);
        }

        // Handle offline players by checking team lists directly
        if (fight instanceof PartySplit) {
            PartySplit ps = (PartySplit) fight;
            if (ps.getTeam1().contains(playerName)) {
                return ChatColor.BLUE + playerName;
            }
            if (ps.getTeam2().contains(playerName)) {
                return ChatColor.RED + playerName;
            }
        }

        return ChatColor.WHITE + playerName;
    }


    private String getPartyColor(Fight fight, Party party) {
        if (party == null || party.getPlayers().isEmpty()) return ChatColor.WHITE.toString();

        // Get a reference player from this party
        Player referencePlayer = party.getPlayers().get(0);
        String referencePlayerName = referencePlayer.getName();

        if (fight instanceof PartySplit) {
            PartySplit ps = (PartySplit) fight;

            // Check by player name (since teams contain strings)
            if (ps.getTeam1().contains(referencePlayerName)) {
                return ChatColor.RED.toString();
            }
            if (ps.getTeam2().contains(referencePlayerName)) {
                return ChatColor.BLUE.toString();
            }

            // Fallback: Check by Player object if needed
            if (ps.getTeam1().contains(referencePlayer)) {
                return ChatColor.RED.toString();
            }
            if (ps.getTeam2().contains(referencePlayer)) {
                return ChatColor.BLUE.toString();
            }

        } else if (fight instanceof PartyVsParty) {
            PartyVsParty pvp = (PartyVsParty) fight;
            if (pvp.getParty1().getPlayers().contains(referencePlayer)) {
                return ChatColor.RED.toString();
            }
            if (pvp.getParty2().getPlayers().contains(referencePlayer)) {
                return ChatColor.BLUE.toString();
            }
        }

        return ChatColor.GOLD.toString(); // Default color if no match found
    }





    private List<Player> getAllPlayers(Fight fight) {
        List<Player> players = new ArrayList<>();
        for (Party party : getPartiesFromFight(fight)) {
            for (Player p : party.getPlayers()) {
                if (p != null && p.isOnline()) {
                    players.add(p);
                }
            }
        }
        return players;
    }

    private Party[] getPartiesFromFight(Fight fight) {
        if (fight instanceof PartySplit) {
            return ((PartySplit) fight).getParties();
        } else if (fight instanceof PartyVsParty) {
            return ((PartyVsParty) fight).getParties();
        }
        return new Party[0];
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
            Object timesPacket = timesConstructor.newInstance(Enum.valueOf((Class<Enum>) enumAction, "TIMES"), titleComponent, fadeIn, stay, fadeOut);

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

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
