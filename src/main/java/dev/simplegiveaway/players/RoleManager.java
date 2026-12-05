/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.players;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.core.Session;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Who may do what.
 *  - giveaway.enter    enter, leave, status
 *  - giveaway.host     start a giveaway and control your own
 *  - giveaway.manager  close or cancel ANY giveaway (backup). Can never withdraw or replace the host.
 *  - giveaway.test     test spins and beam / center piece previews
 *  - giveaway.admin    reload, Discord test, history
 */
public final class RoleManager {
    public static final String ENTER = "giveaway.enter";
    public static final String HOST = "giveaway.host";
    public static final String MANAGER = "giveaway.manager";
    public static final String TEST = "giveaway.test";
    public static final String ADMIN = "giveaway.admin";

    private final SimpleGiveawayPlugin plugin;

    public RoleManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean canEnter(CommandSender s) {
        return s.hasPermission(ENTER);
    }

    public boolean canHost(CommandSender s) {
        return s.hasPermission(HOST) || s.hasPermission(MANAGER);
    }

    public boolean isManager(CommandSender s) {
        return s.hasPermission(MANAGER);
    }

    public boolean canTest(CommandSender s) {
        return s.hasPermission(TEST) || s.hasPermission(ADMIN);
    }

    public boolean isAdmin(CommandSender s) {
        return s.hasPermission(ADMIN);
    }

    /** Staff = anyone who should see system/status messages. */
    public boolean isStaff(CommandSender s) {
        return s.hasPermission(HOST) || s.hasPermission(MANAGER) || s.hasPermission(ADMIN);
    }

    /** Close / cancel: the host of this giveaway, or any manager. */
    public boolean canControl(CommandSender s) {
        if (isManager(s)) {
            return true;
        }
        Session session = plugin.sessions().session();
        return session != null && s instanceof Player p && session.isHost(p.getUniqueId());
    }
}
