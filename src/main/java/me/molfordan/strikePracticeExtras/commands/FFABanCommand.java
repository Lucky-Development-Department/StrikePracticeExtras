package me.molfordan.strikePracticeExtras.commands;

import me.molfordan.strikePracticeExtras.StrikePracticeExtras;
import me.molfordan.strikePracticeExtras.managers.BanManager;
import me.molfordan.strikePracticeExtras.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.UUID;

public class FFABanCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.isOp()) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(ChatColor.RED + "Usage: /ffaban <player> [duration] [reason]");
            sender.sendMessage(ChatColor.RED + "Example: /ffaban Notch 1h Hacking");
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player not found.");
            return true;
        }

        long duration = -1; // -1 = permanent
        if (args.length >= 2) {
            duration = TimeUtil.parseDuration(args[1]);
            if (duration == -1) {
                sender.sendMessage(ChatColor.RED + "Invalid duration format! Use 1s, 5min, 2h, 3d, 1w, 1y.");
                return true;
            }
        }

        String reason = (args.length >= 3)
                ? String.join(" ", Arrays.copyOfRange(args, 2, args.length))
                : "No reason given";

        UUID uuid = target.getUniqueId();
        BanManager.ban(uuid, reason, duration);

        String formatted = TimeUtil.formatDuration(duration);

        sender.sendMessage(ChatColor.GREEN + "Banned " + target.getName() + " for " + formatted + ". Reason: " + reason);
        target.performCommand("spawn");
        target.performCommand("forfeit");
        // Kick player instantly
        target.sendMessage(ChatColor.RED + "You are banned from FFA!\n"
                + ChatColor.RED + "Reason: " + reason + "\n"
                + ChatColor.RED + "Duration: " + formatted);

        return true;
    }
}
