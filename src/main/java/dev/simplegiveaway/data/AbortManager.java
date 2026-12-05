/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.data;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.core.Session;
import dev.simplegiveaway.players.Entrant;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A server restart, stop or crash always cancels the giveaway; nothing is resumed.
 *  - While a real giveaway runs, active.yml holds who is in it.
 *  - Clean shutdown: onDisable turns it into pending.yml with reason "restart".
 *  - Crash: onDisable never ran, so at startup active.yml is still there -> pending.yml with reason "crash".
 *  - Staff see the full notice when they join (until a new giveaway starts); each past entrant sees a
 *    one-line notice once.
 */
public final class AbortManager {
    private final SimpleGiveawayPlugin plugin;
    private boolean staffNotice;
    private String reason = "restart";
    private String host = "-";
    private String prize = "";
    private int count;
    private final Set<UUID> pendingPlayers = new HashSet<>();
    private final Set<UUID> staffSeen = new HashSet<>(); // each staff member sees the notice once

    public AbortManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    private File active() {
        return new File(plugin.getDataFolder(), "active.yml");
    }

    private File pending() {
        return new File(plugin.getDataFolder(), "pending.yml");
    }

    /** Called whenever a real giveaway starts or its entries change. */
    public void saveActive(Session s) {
        if (s == null || s.test()) {
            return;
        }
        YamlConfiguration y = new YamlConfiguration();
        y.set("host", s.hostName());
        y.set("prize", s.prize());
        y.set("started", s.startedAt());
        List<String> list = new ArrayList<>();
        for (Entrant e : s.entries()) {
            list.add(e.uuid() + ";" + e.name());
        }
        y.set("entrants", list);
        try {
            plugin.getDataFolder().mkdirs();
            y.save(active());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save active.yml: " + e.getMessage());
        }
    }

    /** The giveaway ended normally (won or cancelled). */
    public void clearActive() {
        File f = active();
        if (f.exists() && !f.delete()) {
            plugin.getLogger().warning("Could not delete active.yml");
        }
    }

    /** onDisable: a running real giveaway becomes an aborted one. */
    public void onShutdown(Session s) {
        if (s == null || s.test()) {
            clearActive();
            return;
        }
        List<String> list = new ArrayList<>();
        for (Entrant e : s.entries()) {
            list.add(e.uuid().toString());
        }
        writePending("restart", s.hostName(), s.prize(), s.count(), list);
        plugin.history().recordNow("ABORTED", s.hostName(), s.prize(), s.count(), "Server restarted");
        clearActive();
    }

    /** onEnable: detect a crash, then load any pending notices. */
    public void onStartup() {
        File a = active();
        if (a.exists()) {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(a);
            List<String> ids = new ArrayList<>();
            for (String entry : y.getStringList("entrants")) {
                ids.add(entry.split(";", 2)[0]);
            }
            writePending("crash", y.getString("host", "-"), y.getString("prize", ""), ids.size(), ids);
            plugin.history().record("ABORTED", y.getString("host", "-"), y.getString("prize", ""), ids.size(), "Server crashed");
            clearActive();
            plugin.getLogger().warning("The last giveaway was still running when the server went down (crash). It was cancelled.");
        }
        File p = pending();
        if (!p.exists()) {
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(p);
        staffNotice = y.getBoolean("staff-notice", true);
        reason = y.getString("reason", "restart");
        host = y.getString("host", "-");
        prize = y.getString("prize", "");
        count = y.getInt("count", 0);
        pendingPlayers.clear();
        staffSeen.clear();
        for (String id : y.getStringList("staff-seen")) {
            try {
                staffSeen.add(UUID.fromString(id));
            } catch (IllegalArgumentException ignored) {
                // skip bad lines
            }
        }
        for (String id : y.getStringList("players")) {
            try {
                pendingPlayers.add(UUID.fromString(id));
            } catch (IllegalArgumentException ignored) {
                // skip bad lines
            }
        }
    }

    private void writePending(String why, String hostName, String prizeText, int entries, List<String> players) {
        YamlConfiguration y = new YamlConfiguration();
        y.set("staff-notice", true);
        y.set("reason", why);
        y.set("host", hostName);
        y.set("prize", prizeText);
        y.set("count", entries);
        y.set("players", players);
        y.set("staff-seen", new ArrayList<String>());
        try {
            plugin.getDataFolder().mkdirs();
            y.save(pending());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save pending.yml: " + e.getMessage());
        }
    }

    private void savePendingState() {
        if (!staffNotice && pendingPlayers.isEmpty()) {
            File p = pending();
            if (p.exists() && !p.delete()) {
                plugin.getLogger().warning("Could not delete pending.yml");
            }
            return;
        }
        List<String> ids = new ArrayList<>();
        for (UUID id : pendingPlayers) {
            ids.add(id.toString());
        }
        YamlConfiguration y = new YamlConfiguration();
        y.set("staff-notice", staffNotice);
        y.set("reason", reason);
        y.set("host", host);
        y.set("prize", prize);
        y.set("count", count);
        y.set("players", ids);
        List<String> seen = new ArrayList<>();
        for (UUID id : staffSeen) {
            seen.add(id.toString());
        }
        y.set("staff-seen", seen);
        try {
            y.save(pending());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save pending.yml: " + e.getMessage());
        }
    }

    public boolean hasStaffNotice() {
        return staffNotice;
    }

    /** Shows the abort notices to a joining player. Returns true if a staff notice was shown. */
    public boolean deliver(Player p) {
        boolean shown = false;
        if (staffNotice && plugin.roles().isStaff(p) && staffSeen.add(p.getUniqueId())) {
            String why = plugin.messages().raw(reason.equals("crash") ? "abort.reason-crash" : "abort.reason-restart");
            plugin.messages().send(p, "abort.staff-headline");
            plugin.messages().send(p, "abort.staff-reason", "reason", why);
            if (prize == null || prize.isBlank()) {
                plugin.messages().send(p, "abort.staff-details-noprize", "host", host, "count", String.valueOf(count));
            } else {
                plugin.messages().send(p, "abort.staff-details", "prize", prize, "host", host, "count", String.valueOf(count));
            }
            plugin.messages().send(p, "abort.staff-footer");
            shown = true;
            savePendingState();
        }
        if (pendingPlayers.remove(p.getUniqueId())) {
            plugin.messages().send(p, "abort.player");
            savePendingState();
        }
        return shown;
    }

    /** A new real giveaway started: staff no longer need the old notice. */
    public void clearStaffNotice() {
        if (staffNotice) {
            staffNotice = false;
            savePendingState();
        }
    }
}
