package me.molfordan.strikePracticeExtras.listeners;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.events.*;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.party.Party;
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
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class SplitPartyEvent implements Listener {

    private final Map<Fight, Set<BlockState>> fightBlocks = new HashMap<>();
    private final Set<Fight> countdownStarted = new HashSet<>();
    private final Set<UUID> invinciblePlayers = new HashSet<>();

    private static final Set<String> SUPPORTED_KITS = new HashSet<>(
            Arrays.asList("bedfight", "fireballfight", "topfight")
    );

    /* ===========================
       BLOCK PLACE
       =========================== */
    @EventHandler
    public void onPlaceBlock(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (!(fight instanceof PartySplit || fight instanceof PartyVsParty)) return;

        String kitName = fight.getKit().getName().toLowerCase();
        if (!SUPPORTED_KITS.contains(kitName)) return;

        if (!fight.hasStarted() || fight.hasEnded()) {
            if (event.getBlock().getType() == Material.TNT) return;
            event.setCancelled(true);
        }
    }

    /* ===========================
       BED BREAK
       =========================== */
    @EventHandler
    public void onBedBreak(BlockBreakEvent event) {
        Player breaker = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(breaker);
        if (!(fight instanceof PartySplit || fight instanceof PartyVsParty)) return;

        String kit = fight.getKit().getName().toLowerCase();
        if (!kit.equals("bedfight") && !kit.equals("fireballfight")) return;

        if (!fight.hasStarted() || fight.hasEnded()) {
            event.setCancelled(true);
            return;
        }

        if (event.getBlock().getType() != Material.BED_BLOCK) return;

        // Always cancel natural breaking — we’ll handle removal manually if allowed.
        event.setCancelled(true);

        // Identify both halves BEFORE we touch the blocks.
        Block first = event.getBlock();
        Block other = getOtherHalf(first);

        String bedName;
        ChatColor breakerColor;
        boolean ownBed; // computed robustly

        List<Player> destroyedTeamPlayers = new ArrayList<>();
        List<Player> destroyingTeamPlayers = new ArrayList<>();

        if (fight instanceof PartySplit) {
            PartySplit ps = (PartySplit) fight;
            Arena arena = ps.getArena();

            boolean isTeam1Bed = first.getLocation().distanceSquared(arena.getLoc1())
                    < first.getLocation().distanceSquared(arena.getLoc2());

            // Determine breaker team by NAME (team lists are player names)
            boolean breakerInTeam1 = ps.getTeam1().contains(breaker.getName());

            ownBed = (isTeam1Bed && breakerInTeam1) || (!isTeam1Bed && !breakerInTeam1);

            if (isTeam1Bed) {
                bedName = ChatColor.BLUE + "Blue Bed";
                destroyedTeamPlayers = resolveTeam(ps.getTeam1());
                destroyingTeamPlayers = resolveTeam(ps.getTeam2());
                breakerColor = ChatColor.RED; // enemy color
            } else {
                bedName = ChatColor.RED + "Red Bed";
                destroyedTeamPlayers = resolveTeam(ps.getTeam2());
                destroyingTeamPlayers = resolveTeam(ps.getTeam1());
                breakerColor = ChatColor.BLUE; // enemy color
            }

        } else {
            PartyVsParty pvp = (PartyVsParty) fight;
            Arena arena = pvp.getArena();

            boolean isParty1Bed = first.getLocation().distanceSquared(arena.getLoc1())
                    < first.getLocation().distanceSquared(arena.getLoc2());

            boolean breakerInParty1 = inPlayers(pvp.getParty1().getPlayers(), breaker.getUniqueId());
            ownBed = (isParty1Bed && breakerInParty1) || (!isParty1Bed && !breakerInParty1);

            Party ownerParty = isParty1Bed ? pvp.getParty1() : pvp.getParty2();
            Party enemyParty = isParty1Bed ? pvp.getParty2() : pvp.getParty1();

            destroyedTeamPlayers.addAll(ownerParty.getPlayers());
            destroyingTeamPlayers.addAll(enemyParty.getPlayers());

            if (isParty1Bed) {
                bedName = ChatColor.BLUE + "Blue Bed";
                breakerColor = ChatColor.RED;
            } else {
                bedName = ChatColor.RED + "Red Bed";
                breakerColor = ChatColor.BLUE;
            }
        }

        // Prevent breaking your own bed (no block edits happen)
        if (ownBed) {
            breaker.sendMessage(ChatColor.RED + "You cannot break your own bed!");
            return;
        }

        // Save BOTH halves, then remove BOTH halves
        saveBlockState(fight, first);
        if (other != null) saveBlockState(fight, other);

        first.setType(Material.AIR);
        if (other != null) other.setType(Material.AIR);

        // Broadcast message with proper breaker color (enemy of destroyed bed)
        String msg = ChatColor.YELLOW + "" + ChatColor.BOLD + "BED DESTRUCTION " +
                ChatColor.GREEN + "" + ChatColor.BOLD + "/ " + bedName +
                ChatColor.GRAY + " was destroyed by " +
                breakerColor + breaker.getName() + ChatColor.GRAY + "!";
        getAllPlayers(fight).forEach(p -> p.sendMessage(msg));

        // Notify destroyed team
        for (Player m : destroyedTeamPlayers) {
            if (m != null && m.isOnline()) {
                m.getWorld().playSound(m.getLocation(), Sound.ENDERDRAGON_GROWL, 1, 1);
                sendTitle_1_8(m,
                        ChatColor.RED + "BED DESTROYED!",
                        ChatColor.WHITE + "You will no longer respawn!",
                        10, 40, 10);
            }
        }

        // Notify destroying team (optional title)
        for (Player m : destroyingTeamPlayers) {
            if (m != null && m.isOnline()) {
                Bukkit.getLogger().info(m.getName());
                /*
                sendTitle_1_8(m,
                        ChatColor.GREEN + "YOU DESTROYED A BED!",
                        ChatColor.GRAY + "The enemy can no longer respawn!",
                        10, 40, 10);\

                 */
            }
        }
    }

    /* ===========================
       STOP SPECTATING (INVINCIBILITY)
       =========================== */
    @EventHandler
    public void onStopSpectating(PlayerStopSpectatingEvent event) {
        Player player = event.getPlayer();

        // Try to get the fight safely (SP can give null briefly during transition)
        Fight fight = event.getFight();
        if (fight == null) {
            fight = StrikePractice.getAPI().getFight(player);
        }
        if (fight == null) return; // nothing to do

        // Only for PartySplit / PartyVsParty bed kits
        String kit = fight.getKit() != null ? fight.getKit().getName().toLowerCase() : "";
        if (!kit.equals("bedfight") && !kit.equals("fireballfight")) return;
        if (!(fight instanceof PartySplit || fight instanceof PartyVsParty)) return;

        // Pick the correct team spawn for THIS player
        Location spawnPoint = pickTeamSpawn(fight, player);
        if (spawnPoint == null) return;

        // Give short invincibility right away
        invinciblePlayers.add(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(StrikePractice.getInstance(),
                () -> invinciblePlayers.remove(player.getUniqueId()), 60L); // ~3s

        // Delay teleport & clear so we override SP’s own internal teleport
        final Location tp = spawnPoint.clone().add(0, 1, 0);
        final Location toClear = spawnPoint.clone();
        Bukkit.getScheduler().runTaskLater(StrikePractice.getInstance(), () -> {
            player.teleport(tp);
            clearSpawnArea(toClear); // clear ONLY this team's spawn
        }, 2L); // 2 ticks tends to be safer than 0/1 here
    }

    /** Decide which team spawn this player belongs to. */
    private Location pickTeamSpawn(Fight fight, Player p) {
        Arena arena = fight.getArena();
        if (arena == null) return null;

        if (fight instanceof PartySplit) {
            PartySplit ps = (PartySplit) fight;

            // PartySplit#getTeam1/#getTeam2 are collections of player names (Strings)
            Collection<String> t1 = ps.getTeam1();
            if (t1 != null) {
                for (String name : t1) {
                    if (name.equalsIgnoreCase(p.getName())) {
                        return arena.getLoc1();
                    }
                }
            }
            // If not in team1, assume team2
            return arena.getLoc2();
        } else {
            PartyVsParty pvp = (PartyVsParty) fight;

            // Party#getPlayers() returns Player objects – compare by UUID
            Party party1 = pvp.getParty1();
            if (party1 != null) {
                for (Player pl : party1.getPlayers()) {
                    if (pl != null && pl.getUniqueId().equals(p.getUniqueId())) {
                        return arena.getLoc1();
                    }
                }
            }
            // Otherwise, team2
            return arena.getLoc2();
        }
    }







    private void clearSpawnArea(Location spawnPoint) {
        for (int i = 1; i <= 2; i++) {
            Block block = spawnPoint.getBlock().getRelative(BlockFace.UP, i);
            if (block.getType() != Material.AIR) block.setType(Material.AIR);
        }
    }

    /* ===========================
       ENTITY DAMAGE
       =========================== */
    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        Player damager = (Player) event.getDamager();

        Fight fight = StrikePractice.getAPI().getFight(damager);
        if (!(fight instanceof PartySplit)) return;

        String kitName = fight.getKit().getName().toLowerCase();
        if (!kitName.equals("bedfight") && !kitName.equals("fireballfight")) return;

        if (invinciblePlayers.remove(damager.getUniqueId())) {
            damager.sendMessage(ChatColor.RED + "Your invincibility has been removed!");
        }

        if (event.getEntity() instanceof Player) {
            Player victim = (Player) event.getEntity();
            if (invinciblePlayers.contains(victim.getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }

    /* ===========================
       FIGHT END
       =========================== */
    @EventHandler
    public void onFightEnd(FightEndEvent event) {
        Fight fight = event.getFight();
        if (fight instanceof PartySplit || fight instanceof PartyVsParty) {
            String kitName = fight.getKit().getName().toLowerCase();
            if (kitName.equals("bedfight") || kitName.equals("fireballfight")) {
                restoreBlocks(fight);
                countdownStarted.remove(fight);
            }
        }
    }

    /* ===========================
       MOVE DURING COUNTDOWN
       =========================== */
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (!(fight instanceof PartySplit || fight instanceof PartyVsParty)) return;

        String kitName = fight.getKit().getName().toLowerCase();
        if (!SUPPORTED_KITS.contains(kitName)) return;

        if (!fight.hasStarted()) {
            event.setTo(new Location(
                    event.getFrom().getWorld(),
                    event.getFrom().getX(),
                    event.getTo().getY(),
                    event.getFrom().getZ(),
                    event.getTo().getYaw(),
                    event.getTo().getPitch()
            ));
            countdownStarted.add(fight);
        }
    }

    /* ===========================
       COUNTDOWN START
       =========================== */
    @EventHandler
    public void onPartySplitStart(PartySplitStartEvent event) {
        startCountdown(event.getFight(), getAllPlayers(event.getFight()));
    }

    @EventHandler
    public void onPartyVsPartyStart(PartyVsPartyStartEvent event) {
        startCountdown(event.getFight(), getAllPlayers(event.getFight()));
    }

    private void startCountdown(Fight fight, List<Player> players) {
        String kitName = fight.getKit().getName().toLowerCase();
        if (!SUPPORTED_KITS.contains(kitName)) return;

        new BukkitRunnable() {
            int secondsLeft = 4;
            @Override
            public void run() {
                if (secondsLeft > 0) {
                    String s = ChatColor.YELLOW + String.valueOf(secondsLeft);
                    players.forEach(p -> sendTitle_1_8(p, s, "", 0, 20, 0));
                    secondsLeft--;
                } else {
                    cancel();
                }
            }
        }.runTaskTimer(StrikePractice.getInstance(), 20L, 20L);
    }

    /* ===========================
       TNT EXPLOSION
       =========================== */
    @EventHandler
    public void onTNTExplode(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof TNTPrimed)) return;

        TNTPrimed tnt = (TNTPrimed) event.getEntity();
        Player sourcePlayer = (tnt.getSource() instanceof Player) ? (Player) tnt.getSource() : null;
        if (sourcePlayer == null) return;

        Fight fight = StrikePractice.getAPI().getFight(sourcePlayer);
        if (!(fight instanceof PartySplit)) return;

        String kitName = fight.getKit().getName().toLowerCase();
        if (!kitName.equals("bedfight") && !kitName.equals("fireballfight")) return;

        List<Block> toRemove = new ArrayList<>();
        for (Block block : event.blockList()) {
            if (block.getType() == Material.ENDER_STONE || block.getType() == Material.WOOD) {
                saveBlockState(fight, block);
                toRemove.add(block);
            }
        }

        toRemove.forEach(b -> b.setType(Material.AIR));
        event.blockList().clear();
    }

    /* ===========================
       HELPERS
       =========================== */
    private List<Player> resolveTeam(Collection<String> names) {
        List<Player> players = new ArrayList<>();
        for (String n : names) {
            Player p = Bukkit.getPlayerExact(n);
            if (p != null) players.add(p);
        }
        return players;
    }

    private boolean inPlayers(Collection<Player> players, UUID uuid) {
        for (Player p : players) {
            if (p != null && p.getUniqueId().equals(uuid)) return true;
        }
        return false;
    }

    private Block getOtherHalf(Block bedBlock) {
        for (BlockFace face : Arrays.asList(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST)) {
            Block relative = bedBlock.getRelative(face);
            if (relative.getType() == Material.BED_BLOCK) return relative;
        }
        return null;
    }

    private void saveBlockState(Fight fight, Block block) {
        fightBlocks.computeIfAbsent(fight, f -> new HashSet<>()).add(block.getState());
    }

    private void restoreBlocks(Fight fight) {
        Set<BlockState> blocks = fightBlocks.remove(fight);
        if (blocks != null) {
            for (BlockState state : blocks) state.update(true, false);
        }
    }

    private void sendTitle_1_8(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        try {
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
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private List<Player> getAllPlayers(Fight fight) {
        List<Player> players = new ArrayList<>();
        if (fight instanceof PartySplit) {
            for (Party party : ((PartySplit) fight).getParties()) {
                players.addAll(party.getPlayers());
            }
        } else if (fight instanceof PartyVsParty) {
            PartyVsParty pvp = (PartyVsParty) fight;
            players.addAll(pvp.getParty1().getPlayers());
            players.addAll(pvp.getParty2().getPlayers());
        }
        return players;
    }
}
