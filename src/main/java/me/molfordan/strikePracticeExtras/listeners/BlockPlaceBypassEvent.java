package me.molfordan.strikePracticeExtras.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.HashSet;
import java.util.UUID;

public class BlockPlaceBypassEvent implements Listener {

    public HashSet<UUID> bypassed = new HashSet<>();

    @EventHandler
    public void onBreak(org.bukkit.event.block.BlockBreakEvent event){
        Player player = event.getPlayer();


        if(bypassed.contains(player.getUniqueId())) {
            return;
        }
        if(player.getWorld().getName().equals("Main")) event.setCancelled(true);
    }

    @EventHandler
    public void onPlace(org.bukkit.event.block.BlockPlaceEvent event){
        Player player = event.getPlayer();

        if(bypassed.contains(player.getUniqueId())) {
            return;
        }
        if(player.getWorld().getName().equals("Main")) event.setCancelled(true);
    }

    @EventHandler
    public void onInteract(org.bukkit.event.player.PlayerInteractEvent event){
        Player player = event.getPlayer();

        if(bypassed.contains(player.getUniqueId())) {
            return;
        }
        if(player.getWorld().getName().equals("Main")) event.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {

       bypassed.remove(event.getPlayer().getUniqueId());

    }

}
