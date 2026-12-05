/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.display;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.core.Phase;
import dev.simplegiveaway.core.Session;
import dev.simplegiveaway.core.TimerManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The action bar above the hotbar. Entrants see "Giveaway | Entries N" -> "Locked" -> "Spinning Wheel!";
 * the host sees the auto-close countdown. Refreshed twice a second and right away on every change.
 */
public final class HudManager {
    private final SimpleGiveawayPlugin plugin;
    private boolean spinningShown;

    public HudManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        spinningShown = false;
        if (!plugin.configs().config().getBoolean("hud.enabled", true)) {
            return;
        }
        plugin.timers().repeat(TimerManager.HUD, 0L, 10L, this::refresh);
    }

    /** Switches the entrants' bar from "Locked" to "Spinning Wheel!". */
    public void spinning() {
        spinningShown = true;
        refresh();
    }

    public void refresh() {
        if (!plugin.timers().running(TimerManager.HUD)) {
            return;
        }
        Session session = plugin.sessions().session();
        Phase phase = plugin.sessions().phase();
        if (session == null || phase == Phase.IDLE || phase == Phase.FINISHED) {
            stop();
            return;
        }
        String count = session.test() ? "TEST" : String.valueOf(session.count());
        String key = switch (phase) {
            case COUNTDOWN -> "hud.closing";
            case LOCKED -> "hud.locked";
            case SPINNING -> spinningShown ? "hud.spinning" : "hud.locked";
            default -> "hud.open";
        };
        Component bar = plugin.messages().get(key, "count", count, "seconds", String.valueOf(session.countdownLeft()));

        Player host = plugin.sessions().hostPlayer();
        boolean hostTimer = host != null && !session.test() && phase == Phase.OPEN && session.autoCloseAt() > 0;
        for (Player p : viewers(session)) {
            if (hostTimer && p.equals(host)) {
                continue;
            }
            p.sendActionBar(bar);
        }
        if (hostTimer) {
            long left = Math.max(0, (session.autoCloseAt() - System.currentTimeMillis() + 999) / 1000);
            String time = (left / 60) + ":" + String.format("%02d", left % 60);
            host.sendActionBar(plugin.messages().get("hud.host-open", "count", count, "time", time));
        }
    }

    /** Online entrants, plus the host while a timer or test is showing. */
    private Set<Player> viewers(Session session) {
        Set<Player> set = new LinkedHashSet<>();
        for (UUID id : session.entriesMap().keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                set.add(p);
            }
        }
        Player host = plugin.sessions().hostPlayer();
        if (host != null && (session.test() || plugin.configs().config().getBoolean("hud.show-host", true))) {
            set.add(host);
        }
        return set;
    }

    public void stop() {
        boolean wasRunning = plugin.timers().running(TimerManager.HUD);
        plugin.timers().cancel(TimerManager.HUD);
        Session session = plugin.sessions().session();
        if (wasRunning && session != null) {
            for (Player p : viewers(session)) {
                p.sendActionBar(Component.empty());
            }
        }
    }
}
