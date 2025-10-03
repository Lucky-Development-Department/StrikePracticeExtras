package me.molfordan.strikePracticeExtras.listeners;

import me.molfordan.strikePracticeExtras.managers.BanManager;
import me.molfordan.strikePracticeExtras.util.TimeUtil;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.UUID;

public class FFABanListener implements Listener {

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (!BanManager.isBanned(uuid)) return;

        String msg = event.getMessage().toLowerCase();

        if (msg.startsWith("/housingffa")) {
            event.setCancelled(true);

            player.performCommand("spawn");
            player.performCommand("forfeit");

            String reason = BanManager.getReason(uuid);
            long remaining = BanManager.getRemainingDuration(uuid);

            String formatted = (remaining == -1)
                    ? "Permanent"
                    : TimeUtil.formatDuration(remaining);

            player.sendMessage(ChatColor.RED + "You are banned from housing!\n"
                    + ChatColor.RED + "Reason: " + reason + "\n"
                    + ChatColor.RED + "Duration: " + formatted);
        }
    }
}
