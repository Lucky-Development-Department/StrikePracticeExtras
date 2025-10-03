package me.molfordan.strikePracticeExtras.listeners;

import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.fights.duel.Duel;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.*;

public class PlayerDuelRequestTracker implements Listener {

    private static class DuelStats {
        int p1Wins;
        int p2Wins;
        long lastDuelTime;
    }

    // Key: Set of both player names (lowercase), Value: DuelStats
    private final Map<Set<String>, DuelStats> duelHistory = new HashMap<>();

    // Time before reset (ms) → 5 minutes
    private static final long RESET_TIME = 5 * 60 * 1000L;

    @EventHandler
    public void onDuelEnd(DuelEndEvent event) {
        Duel duel = event.getFight();

        // Only handle /duel requests (non-queue, non-premium)
        if (duel.isQueue() || duel.isPremiumQueue()) {
            return;
        }

        Player p1 = Bukkit.getPlayer(duel.getP1());
        Player p2 = Bukkit.getPlayer(duel.getP2());

        if (p1 == null || p2 == null) return;

        // Normalize player names for the map key
        Set<String> key = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        key.add(p1.getName());
        key.add(p2.getName());

        DuelStats stats = duelHistory.getOrDefault(key, new DuelStats());

        // Reset if last duel was more than RESET_TIME ago
        if (System.currentTimeMillis() - stats.lastDuelTime > RESET_TIME) {
            stats.p1Wins = 0;
            stats.p2Wins = 0;
        }

        // Update win counts
        Player winner = event.getWinner();
        if (winner != null) {
            if (winner.getName().equalsIgnoreCase(p1.getName())) {
                stats.p1Wins++;
            } else if (winner.getName().equalsIgnoreCase(p2.getName())) {
                stats.p2Wins++;
            }
        }

        // Update last duel time
        stats.lastDuelTime = System.currentTimeMillis();
        duelHistory.put(key, stats);

        // Send message to both players
        String message = String.format("§a%s §7vs §a%s\n§e%d §7- §e%d",
                p1.getName(), p2.getName(), stats.p1Wins, stats.p2Wins);
        Bukkit.getScheduler().runTaskLater(
                Bukkit.getPluginManager().getPlugin("StrikePracticeExtras"),
                () -> {

                    p1.sendMessage(message);
                    p2.sendMessage(message);

                },
                15L // 2 seconds delay
        );

    }
}
