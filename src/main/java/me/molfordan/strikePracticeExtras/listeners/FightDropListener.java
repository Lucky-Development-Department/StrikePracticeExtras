package me.molfordan.strikePracticeExtras.listeners;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.StrikePracticeAPI;
import ga.strikepractice.events.FightEndEvent;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.party.partyfights.PartyFight;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;

import java.util.*;

public class FightDropListener implements Listener {

    private final Map<Duel, List<Item>> fightDrops = new HashMap<>() ;

    @EventHandler
    public void onItemSpawn(ItemSpawnEvent event) {
        Item item = event.getEntity();
        Player owner = null;

        // Find a nearby player who is in a duel
        for (Player p : event.getLocation().getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(item.getLocation()) < 9) { // 3 block radius
                StrikePracticeAPI api = StrikePractice.getAPI();
                if (api.isInFight(p)) {
                    Fight fight = api.getFight(p);
                    if (fight instanceof Duel) {
                        Duel duel = (Duel) fight;
                        if (!duel.hasEnded()) {
                            owner = p;
                            // store the drop for later cleanup
                            if (!fightDrops.containsKey(duel)) {
                                fightDrops.put(duel, new ArrayList<Item>());
                            }
                            fightDrops.get(duel).add(item);
                            return;
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void onFightEnd(FightEndEvent event) {
        Fight fight = event.getFight();
        if (fight instanceof Duel) {
            Duel duel = (Duel) fight;
            List<Item> drops = fightDrops.remove(duel);
            if (drops != null) {
                for (Item item : drops) {
                    if (item != null && !item.isDead()) {
                        item.remove();
                    }
                }
            }
        }
    }
}
