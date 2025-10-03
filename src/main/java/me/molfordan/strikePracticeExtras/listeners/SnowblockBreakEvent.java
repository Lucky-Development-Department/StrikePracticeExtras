package me.molfordan.strikePracticeExtras.listeners;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.FightEndEvent;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartyFight; // <-- import this
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import me.molfordan.strikePracticeExtras.StrikePracticeExtras;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class SnowblockBreakEvent implements Listener {

    private final Map<Fight, Set<BlockState>> fightBlocks = new HashMap<>();

    @EventHandler
    public void onSnowBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(player);

        if (player.getWorld().getName().equals("Main")) return;

        if (isFighting(fight)) {


            if (fight.getKit().getName().equalsIgnoreCase("spleef")) {
                if (!fight.hasStarted() || fight.hasEnded()) {
                    event.setCancelled(true);
                    return;
                }

                if (event.getBlock().getType() == Material.SNOW_BLOCK) {
                    event.setCancelled(true);
                    saveBlockState(fight, event.getBlock());
                    event.getBlock().setType(Material.AIR);
                    player.getInventory().addItem(new ItemStack(Material.SNOW_BALL, 4));
                }
            }
        }

        if (fight instanceof PartyFight) {

            if (fight.getKit().getName().equalsIgnoreCase("spleef")) {
                if (!fight.hasStarted() || fight.hasEnded()) {
                    event.setCancelled(true);
                    return;
                }

                if (event.getBlock().getType() == Material.SNOW_BLOCK) {
                    event.setCancelled(true);
                    saveBlockState(fight, event.getBlock());
                    event.getBlock().setType(Material.AIR);
                    player.getInventory().addItem(new ItemStack(Material.SNOW_BALL, 4));
                }
            }
        }
    }

    @EventHandler
    public void onSnowballHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Snowball)) return;
        if (!(event.getEntity().getShooter() instanceof Player)) return;

        Player player = (Player) event.getEntity().getShooter();
        Fight fight = StrikePractice.getAPI().getFight(player);

        if (player.getWorld().getName().equals("Main")) return;

        if (isFighting(fight)) {
            if (fight.getKit().getName().equalsIgnoreCase("spleef")) {
                if (!fight.hasStarted() || fight.hasEnded()) return;

                Location loc = event.getEntity().getLocation();
                Block block = loc.getBlock();

                if (block.getType() == Material.SNOW_BLOCK) {
                    saveBlockState(fight, block);
                    block.setType(Material.AIR);
                } else {
                    Block below = block.getRelative(BlockFace.DOWN);
                    if (below.getType() == Material.SNOW_BLOCK) {
                        saveBlockState(fight, below);
                        below.setType(Material.AIR);
                    }
                }
            }
        }

        if (fight instanceof PartyFight) {
            if (fight.getKit().getName().equalsIgnoreCase("spleef")) {
                if (!fight.hasStarted() || fight.hasEnded()) return;

                Location loc = event.getEntity().getLocation();
                Block block = loc.getBlock();

                if (block.getType() == Material.SNOW_BLOCK) {
                    saveBlockState(fight, block);
                    block.setType(Material.AIR);
                } else {
                    Block below = block.getRelative(BlockFace.DOWN);
                    if (below.getType() == Material.SNOW_BLOCK) {
                        saveBlockState(fight, below);
                        below.setType(Material.AIR);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onFightEnd(FightEndEvent event) {
        Fight fight = event.getFight();
        if (isFighting(fight)) {
            if (fight.getKit().getName().equalsIgnoreCase("spleef")) {
                restoreBlocks(fight);
            }
        }

        if (fight instanceof PartyFight) {
            if (fight.getKit().getName().equalsIgnoreCase("spleef")) {
                restoreBlocks(fight);
            }
        }
    }

    private void saveBlockState(Fight fight, Block block) {
        fightBlocks.computeIfAbsent(fight, f -> new HashSet<>()).add(block.getState());
    }

    private void restoreBlocks(Fight fight) {
        Set<BlockState> blocks = fightBlocks.remove(fight);
        if (blocks != null) {
            for (BlockState state : blocks) {
                state.update(true, false);
            }
        }
    }

    private static boolean isFighting(Fight fight) {
        return fight instanceof Duel;
    }
}
