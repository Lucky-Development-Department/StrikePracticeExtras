package me.molfordan.strikePracticeExtras.listeners;

import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerUnrankedWinEvent implements Listener {
    @EventHandler
    public void onDuelEnd(DuelEndEvent event) {
        Duel duel = event.getFight();

        // Only proceed if it's a standard non-premium queue duel
        if (!duel.isQueue() || duel.isPremiumQueue()) {
            return;
        }

        // Also skip if the kit uses Elo / ranked mechanics
        if (duel.getKit().isElo()) {
            return;
        }

        Player winner = event.getWinner();
        Player loser = event.getLoser();
        if (winner == null || !winner.isOnline()) return;
        if (loser == null || !loser.isOnline()) return;

        Bukkit.getScheduler().runTaskLater(
                Bukkit.getPluginManager().getPlugin("StrikePracticeExtras"),
                () -> {
                    String cmd = "addstreak " + winner.getName() + " " + duel.getKit().getName() + " 1";
                    String cmd2 = "removestreak " + loser.getName() + " " + duel.getKit().getName();
                    String cmd3 = "addmatch " + loser.getName() + " " + duel.getKit().getName()+ " 1";
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd2);
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd3);
                },
                10L
        );

        Bukkit.getScheduler().runTaskLater(
                Bukkit.getPluginManager().getPlugin("StrikePracticeExtras"),
                () -> {

                    String cmd = "addvaluerank " + winner.getName() + " " + duel.getKit().getName() + " 1";


                    Bukkit.getLogger().info(cmd);


                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);

                },
                15L // 2 seconds delay
        );
    }
}
