package me.molfordan.strikePracticeExtras.commands;

import me.molfordan.strikePracticeExtras.managers.BanManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;

import java.util.UUID;

public class FFAUnbanCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.isOp())  {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }

        if (args.length != 1) {
            sender.sendMessage(ChatColor.RED + "Usage: /ffaunban <player>");
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        UUID uuid = target.getUniqueId();

        if (!BanManager.isBanned(uuid)) {
            sender.sendMessage(ChatColor.YELLOW + target.getName() + " is not banned from FFA commands.");
            return true;
        }

        BanManager.unban(uuid);
        sender.sendMessage(ChatColor.GREEN + "Unbanned " + target.getName() + " from FFA commands.");
        return true;
    }
}
