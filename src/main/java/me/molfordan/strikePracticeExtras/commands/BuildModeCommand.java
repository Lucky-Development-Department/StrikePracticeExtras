package me.molfordan.strikePracticeExtras.commands;

import me.molfordan.strikePracticeExtras.listeners.BlockPlaceBypassEvent;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BuildModeCommand implements CommandExecutor {

    private BlockPlaceBypassEvent blockEvent;

    public BuildModeCommand(BlockPlaceBypassEvent blockEvent) {
        this.blockEvent = blockEvent;
    }
    @Override
    public boolean onCommand(CommandSender sender, Command command, String s, String[] args) {

        if(!(sender instanceof Player)) return true;

        Player player = (Player) sender;



        if (!sender.isOp()) return true;


        if (blockEvent.bypassed.contains(player.getUniqueId())) {
            blockEvent.bypassed.remove(player.getUniqueId());
            player.sendMessage(ChatColor.GREEN +"Build mode disabled!");
        } else {
            blockEvent.bypassed.add(player.getUniqueId());
            player.sendMessage(ChatColor.RED +"Build mode enabled!");
        }
        return true;
    }
}
