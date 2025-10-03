package me.molfordan.strikePracticeExtras.listeners;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;

public class AnvilInteractEvent implements Listener {
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvilClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;

        Player player = event.getPlayer();
        if (!player.getWorld().getName().equalsIgnoreCase("Main")) return;

        if (event.getClickedBlock().getType() == Material.ANVIL) {
            event.setCancelled(true); // Blocks animation & sound
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvilOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player)) return;
        Player player = (Player) event.getPlayer();

        if (!player.getWorld().getName().equalsIgnoreCase("Main")) return;

        if (event.getInventory().getType() == InventoryType.ANVIL) {
            event.setCancelled(true); // Stops GUI from opening
        }
    }


}
