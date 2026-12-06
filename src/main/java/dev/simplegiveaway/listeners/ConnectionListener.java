/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.listeners;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.core.Session;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Everything that happens when a player joins. Entries are kept by UUID, so leaving and rejoining never
 * removes anyone from a giveaway; a rejoining entrant gets the HUD back automatically on its next refresh.
 *
 * On join (after a short delay so it lands after the server's join messages):
 *  1. abort notices (staff: full notice; past entrants: one line)
 *  2. staff: "System Ready" or the running giveaway's status
 *  3. a host who was offline when their giveaway ended: who won
 *  4. admins: a new plugin version is available (update checker)
 */
public final class ConnectionListener implements Listener {
    private final SimpleGiveawayPlugin plugin;

    public ConnectionListener(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            plugin.recovery().deliver(player);
            if (plugin.roles().isStaff(player) && plugin.getConfig().getBoolean("staff.login-status", true)) {
                Session s = plugin.sessions().session();
                if (s != null && !s.test()) {
                    plugin.messages().send(player, "staff.in-progress", "phase", plugin.sessions().phase().label(),
                            "count", String.valueOf(s.count()), "host", s.hostName());
                    plugin.updates().status(player);
                } else if (!plugin.updates().status(player)) {
                    // admins get one line from the update checker; everyone else (or before the check) gets this
                    plugin.messages().send(player, "staff.system-ready");
                }
            }
            plugin.sequence().deliverMissedWinner(player);
        }, 40L);
    }
}
