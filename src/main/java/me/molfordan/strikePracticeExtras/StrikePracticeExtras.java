package me.molfordan.strikePracticeExtras;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.StrikePracticeAPI;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartyFight;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import me.molfordan.strikePracticeExtras.commands.BuildModeCommand;
import me.molfordan.strikePracticeExtras.commands.FFABanCommand;
import me.molfordan.strikePracticeExtras.commands.FFAUnbanCommand;
import me.molfordan.strikePracticeExtras.listeners.*;
import me.molfordan.strikePracticeExtras.managers.BanManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class StrikePracticeExtras extends JavaPlugin {

    private BlockPlaceBypassEvent blockPlaceBypassEvent;

    @Override
    public void onEnable() {
        if (Bukkit.getPluginManager().getPlugin("StrikePractice") != null) {
            getLogger().info("StrikePractice API is available!");
        } else {
            getLogger().warning("StrikePractice plugin not found!");
        }
        BanManager.init(this.getDataFolder());
        getCommand("ffaban").setExecutor(new FFABanCommand());
        getCommand("ffaunban").setExecutor(new FFAUnbanCommand());
        getServer().getPluginManager().registerEvents(new FFABanListener(), this);

        this.blockPlaceBypassEvent = new BlockPlaceBypassEvent();
        getServer().getPluginManager().registerEvents(blockPlaceBypassEvent, this);
        getCommand("buildmode").setExecutor(new BuildModeCommand(blockPlaceBypassEvent));

        getServer().getPluginManager().registerEvents(new AnvilInteractEvent(), this);
        getServer().getPluginManager().registerEvents(new SnowblockBreakEvent(), this);
        getServer().getPluginManager().registerEvents(new BedBreakEvent(), this);
        getServer().getPluginManager().registerEvents(new PlayerKillEvent(), this);
        getServer().getPluginManager().registerEvents(new FightDropListener(), this);
        getServer().getPluginManager().registerEvents(new PlayerUnrankedWinEvent(), this);
        getServer().getPluginManager().registerEvents(new PlayerDuelRequestTracker(), this);
        getServer().getPluginManager().registerEvents(new SplitPartyEvent(), this);
        getServer().getPluginManager().registerEvents(new PlayerKillPartyEvent(), this);


    }



    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }


    public static StrikePracticeExtras getInstance() {
        return StrikePracticeExtras.getPlugin(StrikePracticeExtras.class);
    }
}
