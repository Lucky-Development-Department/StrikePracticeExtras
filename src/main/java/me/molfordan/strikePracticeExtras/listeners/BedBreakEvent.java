package me.molfordan.strikePracticeExtras.listeners;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.StrikePracticeAPI;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.events.DuelStartEvent;
import ga.strikepractice.events.FightEndEvent;
import ga.strikepractice.events.PlayerStopSpectatingEvent;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.party.partyfights.PartyFight;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class BedBreakEvent implements Listener {

    private final Map<Fight, Set<BlockState>> fightBlocks = new HashMap<>();
    private final Set<Fight> countdownStarted = new HashSet<>();
    private final Set<UUID> invinciblePlayers = new HashSet<>();

    @EventHandler
    public void onPlaceBlock(BlockPlaceEvent event) {
        //Bukkit.getLogger().info("onPlaceBlock event triggered.");
        Player player = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(player);

        if (isFighting(fight)) {
            Duel duel = (Duel) fight;
            Bukkit.getLogger().info(player.getName() + " is in a fight. Kit: " + duel.getKit().getName());

            if (!duel.getKit().getName().equalsIgnoreCase("bedfight")
                    && !duel.getKit().getName().equalsIgnoreCase("fireballfight")
                    && !duel.getKit().getName().equalsIgnoreCase("topfight")) {
                Bukkit.getLogger().info("Kit does not match, returning.");
                return;
            }

            if (!duel.hasStarted() || duel.hasEnded()) {
                if (event.getBlock().getType() == Material.TNT) {
                    Bukkit.getLogger().info("Player tried to place TNT before duel started/ended, allowing.");
                    return;
                }
                event.setCancelled(true);
                Bukkit.getLogger().info("Player tried to place block before duel started/ended, cancelling.");
            }
        }
    }

    @EventHandler
    public void onBedBreak(BlockBreakEvent event) {
        //Bukkit.getLogger().info("onBedBreak event triggered.");
        Player breaker = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(breaker);

        if (!isFighting(fight)) {
            Bukkit.getLogger().info("Player is not in a fight, returning.");
            return;
        }

        Duel duel = (Duel) fight;
        String kit = duel.getKit().getName();
        Bukkit.getLogger().info(breaker.getName() + " is in a fight. Kit: " + kit);

        if (!kit.equalsIgnoreCase("bedfight") && !kit.equalsIgnoreCase("fireballfight")) {
            Bukkit.getLogger().info("Kit does not match, returning.");
            return;
        }

        if (!duel.hasStarted() || duel.hasEnded()) {
            event.setCancelled(true);
            Bukkit.getLogger().info("Duel hasn't started or has ended, cancelling break event.");
            return;
        }

        if (event.getBlock().getType() != Material.BED_BLOCK) {
            Bukkit.getLogger().info("Broken block is not a bed, returning.");
            return;
        }

        Bukkit.getLogger().info(breaker.getName() + " is attempting to break a bed.");
        // --- Determine bed owner by proximity
        int ownerIndex = getBedOwnerIndexByProximity(duel, event.getBlock()); // 1 = P1, 2 = P2, 0 = unknown
        String p1Name = duel.getP1();
        String p2Name = duel.getP2();

        // Block breaking your own bed
        if ((ownerIndex == 1 && breaker.getName().equalsIgnoreCase(p1Name)) ||
                (ownerIndex == 2 && breaker.getName().equalsIgnoreCase(p2Name))) {
            breaker.sendMessage(ChatColor.RED + "You cannot break your own bed!");
            event.setCancelled(true);
            Bukkit.getLogger().info(breaker.getName() + " tried to break their own bed, cancelling.");
            return;
        }
        Bukkit.getLogger().info("Bed breaking attempt passed checks for " + breaker.getName() + ".");

        // Cancel and remove manually
        event.setCancelled(true);
        saveBedBlocks(fight, event.getBlock());
        event.getBlock().setType(Material.AIR);
        Block otherHalf = getOtherHalf(event.getBlock());
        if (otherHalf != null) {
            saveBedBlocks(fight, otherHalf);
            otherHalf.setType(Material.AIR);
        }

        // Decide colors/text by owner index
        String bedTeam;
        String breakerColored;
        Player ownerOfBed;

        Player p1 = Bukkit.getPlayer(p1Name);
        Player p2 = Bukkit.getPlayer(p2Name);

        if (ownerIndex == 1) {
            bedTeam = "§cRed Bed";
            breakerColored = "§9" + breaker.getName();
            ownerOfBed = p1;
            Bukkit.getLogger().info("Red team's bed was destroyed.");
        } else if (ownerIndex == 2) {
            bedTeam = "§9Blue Bed";
            breakerColored = "§c" + breaker.getName();
            ownerOfBed = p2;
            Bukkit.getLogger().info("Blue team's bed was destroyed.");
        } else {
            bedTeam = "§9Blue Bed";
            breakerColored = "§c" + breaker.getName();
            ownerOfBed = breaker.getName().equalsIgnoreCase(p1Name) ? p2 : p1;
            Bukkit.getLogger().info("Unknown bed owner, defaulting to blue bed.");
        }

        String message = "§e§lBED DESTRUCTION §a§l/ " + bedTeam + " §7was destroyed by " + breakerColored + "§7!";
        if (p1 != null) p1.sendMessage(message);
        if (p2 != null) p2.sendMessage(message);

        if (ownerOfBed != null && ownerOfBed.isOnline()) {
            ownerOfBed.getWorld().playSound(ownerOfBed.getLocation(), Sound.ENDERDRAGON_GROWL, 1, 1);
            sendTitle_1_8(ownerOfBed,
                    "§cBED DESTROYED!",
                    "§fYou will no longer respawn!",
                    10, 40, 10);
            Bukkit.getLogger().info("Sent title to the bed's owner: " + ownerOfBed.getName());
        }
    }

    @EventHandler
    public void onDirtBreakBlock(BlockBreakEvent event) {
        //Bukkit.getLogger().info("onDirtBreakBlock event triggered.");
        Player breaker = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(breaker);
        if (!isFighting(fight)) {
            Bukkit.getLogger().info("Player not in fight, returning.");
            return;
        }
        if (event.getBlock().getType().equals(Material.DIRT)) {
            event.setCancelled(true);
            Bukkit.getLogger().info("Player " + breaker.getName() + " tried to break dirt block, cancelling.");
        }
    }

    private int getBedOwnerIndexByProximity(Duel duel, Block bedBlock) {
        Bukkit.getLogger().info("Calculating bed owner by proximity.");
        Arena arena = duel.getArena();
        Location loc1 = arena != null ? arena.getLoc1() : null;
        Location loc2 = arena != null ? arena.getLoc2() : null;

        if (loc1 == null || loc2 == null) {
            Bukkit.getLogger().info("Arena locations are null, returning 0.");
            return 0;
        }
        if (!Objects.equals(loc1.getWorld(), bedBlock.getWorld()) ||
                !Objects.equals(loc2.getWorld(), bedBlock.getWorld())) {
            Bukkit.getLogger().info("Worlds do not match, returning 0.");
            return 0;
        }

        double d1 = bedBlock.getLocation().distanceSquared(loc1);
        double d2 = bedBlock.getLocation().distanceSquared(loc2);
        int owner = (d1 <= d2) ? 1 : 2;
        Bukkit.getLogger().info("Calculated owner index: " + owner);
        return owner;
    }

    @EventHandler
    public void onStopSpectating(PlayerStopSpectatingEvent event) {
        Bukkit.getLogger().info("onStopSpectating event triggered.");
        Fight fight = event.getFight();
        if (isFighting(fight)) {
            Duel duel = (Duel) event.getFight();

            if (!duel.getKit().getName().equalsIgnoreCase("bedfight") &&
                    !duel.getKit().getName().equalsIgnoreCase("fireballfight")) {
                Bukkit.getLogger().info("Kit does not match, returning.");
                return;
            }

            Player player = event.getPlayer();
            Arena arena = duel.getArena();

            Location spawnPoint = player.getName().equalsIgnoreCase(duel.getP1())
                    ? arena.getLoc1() : arena.getLoc2();
            player.teleport(spawnPoint.clone().add(0, 1, 0));
            Bukkit.getLogger().info(player.getName() + " teleported to spawn point.");

            invinciblePlayers.add(player.getUniqueId());
            Bukkit.getLogger().info("Added " + player.getName() + " to invincible players set.");

            Bukkit.getScheduler().runTaskLater(StrikePractice.getInstance(), () -> {
                invinciblePlayers.remove(player.getUniqueId());
                Bukkit.getLogger().info("Removed " + player.getName() + " from invincible players set after 60 ticks.");
            }, 60L);

            Bukkit.getScheduler().runTaskLater(StrikePractice.getInstance(), () ->
                    clearSpawnArea(spawnPoint), 0L);
        }
    }

    private void clearSpawnArea(Location spawnPoint) {
        Bukkit.getLogger().info("Clearing spawn area at " + spawnPoint);
        Block baseBlock = spawnPoint.getBlock();
        Block aboveBlock = baseBlock.getRelative(BlockFace.UP);
        Block twoAboveBlock = aboveBlock.getRelative(BlockFace.UP);

        if (aboveBlock.getType() != Material.AIR) aboveBlock.setType(Material.AIR);
        if (twoAboveBlock.getType() != Material.AIR) twoAboveBlock.setType(Material.AIR);
        Bukkit.getLogger().info("Spawn area cleared.");
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        //Bukkit.getLogger().info("onEntityDamageByEntity event triggered.");
        if (!(event.getDamager() instanceof Player)) {
            Bukkit.getLogger().info("Damager is not a player, returning.");
            return;
        }
        Player damager = (Player) event.getDamager();

        Fight fight = StrikePractice.getAPI().getFight(damager);
        if (isFighting(fight)) {
            Duel duel = (Duel) fight;
            if (!duel.getKit().getName().equalsIgnoreCase("bedfight")
                    && !duel.getKit().getName().equalsIgnoreCase("fireballfight")) {
                Bukkit.getLogger().info("Kit does not match, returning.");
                return;
            }

            if (invinciblePlayers.remove(damager.getUniqueId())) {
                damager.sendMessage("§cYour invincibility has been removed!");
                Bukkit.getLogger().info("Removed invincibility from " + damager.getName() + " due to attacking.");
            }

            if (event.getEntity() instanceof Player) {
                Player victim = (Player) event.getEntity();
                if (invinciblePlayers.contains(victim.getUniqueId())) {
                    event.setCancelled(true);
                    Bukkit.getLogger().info("Cancelled damage on invincible player: " + victim.getName());
                }
            }
        }
    }

    @EventHandler
    public void onFightEnd(FightEndEvent event) {
        //Bukkit.getLogger().info("onFightEnd event triggered.");
        Fight fight = event.getFight();
        if (isFighting(fight)) {
            Duel duel = (Duel) fight;
            String kit = duel.getKit().getName();

            if (kit.equalsIgnoreCase("bedfight") || kit.equalsIgnoreCase("fireballfight")) {
                Bukkit.getLogger().info("Bedfight or Fireballfight ended. Restoring blocks and rolling back arena.");
                restoreBlocks(fight);
                countdownStarted.remove(fight);

                // --- Reset the whole arena (works for duels & queues)
                Arena arena = duel.getArena();
                if (arena != null) {
                    Bukkit.getScheduler().runTaskLater(StrikePractice.getInstance(), () -> {
                        arena.quickRollback(); // or arena.rollbackArena() for full reset
                        Bukkit.getLogger().info("Arena rollback initiated.");
                    }, 20L);
                }
            }
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        //Bukkit.getLogger().info("onPlayerMove event triggered.");
        Player player = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(player);

        if (isFighting(fight)) {
            Duel duel = (Duel) fight;

            if (!duel.getKit().getName().equalsIgnoreCase("bedfight")
                    && !duel.getKit().getName().equalsIgnoreCase("fireballfight")
                    && !duel.getKit().getName().equalsIgnoreCase("topfight")) {
                Bukkit.getLogger().info("Kit does not match, returning.");
                return;
            }

            if (!duel.hasStarted()) {
                event.setTo(new Location(
                        event.getFrom().getWorld(),
                        event.getFrom().getX(),
                        event.getTo().getY(),
                        event.getFrom().getZ(),
                        event.getTo().getYaw(),
                        event.getTo().getPitch()
                ));
                Bukkit.getLogger().info("Duel not started, cancelling horizontal movement for " + player.getName() + ".");

                if (!countdownStarted.contains(fight)) {
                    countdownStarted.add(fight);
                    Bukkit.getLogger().info("Countdown started for fight: " + fight.getKit().getName());
                }
            }
        }
    }

    @EventHandler
    public void onDuelStart(DuelStartEvent event) {
        //Bukkit.getLogger().info("onDuelStart event triggered.");
        Duel duel = event.getFight();
        if (!duel.getKit().getName().equalsIgnoreCase("bedfight")
                && !duel.getKit().getName().equalsIgnoreCase("fireballfight")
                && !duel.getKit().getName().equalsIgnoreCase("topfight")) {
            Bukkit.getLogger().info("Kit does not match, returning.");
            return;
        }
        Bukkit.getLogger().info("Duel started for kit: " + duel.getKit().getName() + ". Starting countdown.");

        Player p1 = Bukkit.getPlayer(duel.getP1());
        Player p2 = Bukkit.getPlayer(duel.getP2());

        int countdown = 4;

        new BukkitRunnable() {
            int secondsLeft = countdown;
            @Override
            public void run() {
                if (secondsLeft > 0) {
                    String s = "§e" + secondsLeft;
                    if (p1 != null) sendTitle_1_8(p1, s, "", 0, 20, 0);
                    if (p2 != null) sendTitle_1_8(p2, s, "", 0, 20, 0);
                    Bukkit.getLogger().info("Countdown: " + secondsLeft + " seconds left.");
                    secondsLeft--;
                } else {
                    cancel();
                    Bukkit.getLogger().info("Countdown finished.");
                }
            }
        }.runTaskTimer(StrikePractice.getInstance(), 20L, 20L);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        //Bukkit.getLogger().info("onCommand event triggered.");
        Player player = event.getPlayer();

        StrikePracticeAPI api = StrikePractice.getAPI();
        Fight fight = api.getFight(player);
        if (fight instanceof Duel || fight instanceof PartyFight) {
            String cmd = "/spawn";
            if (event.getMessage().equalsIgnoreCase(cmd)) {
                event.setCancelled(true);
                Bukkit.getLogger().info("Cancelled command " + event.getMessage() + " for player " + player.getName() + " during a fight.");
            }
        }
    }

    private void saveBedBlocks(Fight fight, Block block) {
        Bukkit.getLogger().info("Saving bed blocks for fight " + fight.getArena().getName());
        saveBlockState(fight, block);
        Block otherHalf = getOtherHalf(block);
        if (otherHalf != null) saveBlockState(fight, otherHalf);
        Bukkit.getLogger().info("Finished saving bed blocks.");
    }

    private Block getOtherHalf(Block bedBlock) {
        Bukkit.getLogger().info("Finding other half of the bed at " + bedBlock.getLocation());
        for (BlockFace face : Arrays.asList(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST)) {
            Block relative = bedBlock.getRelative(face);
            if (relative.getType() == Material.BED_BLOCK) {
                Bukkit.getLogger().info("Found other half.");
                return relative;
            }
        }
        Bukkit.getLogger().info("Other half not found.");
        return null;
    }

    private void saveBlockState(Fight fight, Block block) {
        fightBlocks.computeIfAbsent(fight, f -> new HashSet<>()).add(block.getState());
        Bukkit.getLogger().info("Saved block state at " + block.getLocation());
    }

    private void restoreBlocks(Fight fight) {
        Bukkit.getLogger().info("Restoring blocks for fight " + fight.getArena().getName());
        Set<BlockState> blocks = fightBlocks.remove(fight);
        if (blocks != null) {
            Bukkit.getLogger().info("Found " + blocks.size() + " blocks to restore.");
            for (BlockState state : blocks) state.update(true, false);
            Bukkit.getLogger().info("Blocks restored.");
        } else {
            Bukkit.getLogger().info("No blocks found to restore for this fight.");
        }
    }

    private void sendTitle_1_8(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        try {
            Bukkit.getLogger().info("Attempting to send title to " + player.getName() + ".");
            Object chatTitle = net.minecraft.server.v1_8_R3.IChatBaseComponent.ChatSerializer
                    .a("{\"text\":\"" + title + "\"}");
            Object chatSubtitle = net.minecraft.server.v1_8_R3.IChatBaseComponent.ChatSerializer
                    .a("{\"text\":\"" + subtitle + "\"}");

            net.minecraft.server.v1_8_R3.PacketPlayOutTitle titlePacket =
                    new net.minecraft.server.v1_8_R3.PacketPlayOutTitle(
                            net.minecraft.server.v1_8_R3.PacketPlayOutTitle.EnumTitleAction.TITLE,
                            (net.minecraft.server.v1_8_R3.IChatBaseComponent) chatTitle);
            net.minecraft.server.v1_8_R3.PacketPlayOutTitle subtitlePacket =
                    new net.minecraft.server.v1_8_R3.PacketPlayOutTitle(
                            net.minecraft.server.v1_8_R3.PacketPlayOutTitle.EnumTitleAction.SUBTITLE,
                            (net.minecraft.server.v1_8_R3.IChatBaseComponent) chatSubtitle);

            net.minecraft.server.v1_8_R3.PacketPlayOutTitle lengthPacket =
                    new net.minecraft.server.v1_8_R3.PacketPlayOutTitle(fadeIn, stay, fadeOut);

            ((org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer) player).getHandle().playerConnection.sendPacket(lengthPacket);
            ((org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer) player).getHandle().playerConnection.sendPacket(titlePacket);
            ((org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer) player).getHandle().playerConnection.sendPacket(subtitlePacket);
            Bukkit.getLogger().info("Successfully sent title.");
        } catch (Exception e) {
            e.printStackTrace();
            Bukkit.getLogger().warning("Failed to send title to " + player.getName() + " due to an exception.");
        }
    }

    @EventHandler
    public void onTNTExplode(EntityExplodeEvent event) {
        Bukkit.getLogger().info("onTNTExplode event triggered.");
        if (!(event.getEntity() instanceof TNTPrimed)) {
            Bukkit.getLogger().info("Entity is not TNT, returning.");
            return;
        }

        TNTPrimed tnt = (TNTPrimed) event.getEntity();
        Player sourcePlayer = (tnt.getSource() instanceof Player) ? (Player) tnt.getSource() : null;
        if (sourcePlayer == null) {
            Bukkit.getLogger().info("TNT source is not a player, returning.");
            return;
        }

        Fight fight = StrikePractice.getAPI().getFight(sourcePlayer);
        if (isFighting(fight)) {
            Duel duel = (Duel) fight;
            String kitName = duel.getKit().getName().toLowerCase();
            if (!kitName.equals("bedfight") && !kitName.equals("fireballfight")) {
                Bukkit.getLogger().info("Kit is not bedfight or fireballfight, returning.");
                return;
            }

            Bukkit.getLogger().info("Handling TNT explosion for a valid fight.");
            List<Block> toRemove = new ArrayList<>();
            for (Block block : event.blockList()) {
                if (block.getType() == Material.ENDER_STONE || block.getType() == Material.WOOD) {
                    saveBlockState(fight, block);
                    toRemove.add(block);
                    Bukkit.getLogger().info("Block to be removed: " + block.getType() + " at " + block.getLocation());
                }
            }

            for (Block block : toRemove) block.setType(Material.AIR);
            event.blockList().clear();
            Bukkit.getLogger().info("TNT explosion block list cleared.");
        }
    }

    private static boolean isFighting(Fight fight) {
        boolean result = fight instanceof Duel;
        //Bukkit.getLogger().info("isFighting check, result: " + result);
        return result;
    }
}