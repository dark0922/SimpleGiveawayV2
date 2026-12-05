/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.core;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * The single source of truth for what the giveaway is doing right now. Every other manager asks this
 * class for the phase and the session instead of tracking its own copy.
 */
public final class SessionManager {
    private final SimpleGiveawayPlugin plugin;
    private Phase phase = Phase.IDLE;
    private Session session;

    public SessionManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public Phase phase() {
        return phase;
    }

    public Session session() {
        return session;
    }

    public boolean idle() {
        return phase == Phase.IDLE || session == null;
    }

    public boolean running() {
        return !idle();
    }

    /** A real giveaway (not a /giveaway test) is running. */
    public boolean realRunning() {
        return running() && !session.test();
    }

    public void begin(Session newSession) {
        this.session = newSession;
        set(Phase.OPEN);
    }

    public void set(Phase next) {
        if (next == phase) {
            return;
        }
        plugin.debug().log("Phase " + phase + " -> " + next + (session != null && session.test() ? " (test)" : ""));
        this.phase = next;
    }

    /** Ends the giveaway and forgets the session. */
    public void end() {
        set(Phase.IDLE);
        session = null;
    }

    public boolean isHost(UUID id) {
        return session != null && session.isHost(id);
    }

    /** The host as an online player, or null. */
    public Player hostPlayer() {
        return session == null || session.hostId() == null ? null : Bukkit.getPlayer(session.hostId());
    }
}
