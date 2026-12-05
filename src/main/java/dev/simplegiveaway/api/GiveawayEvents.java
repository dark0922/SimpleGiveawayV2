/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.api;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Events other plugins can listen to. They are notifications only (not cancellable).
 * Example: @EventHandler public void onWin(GiveawayEvents.Win e) { ... }
 */
public final class GiveawayEvents {
    private GiveawayEvents() {
    }

    /** A real giveaway started. */
    public static final class Start extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final String host;
        private final String prize;

        public Start(String host, String prize) {
            this.host = host;
            this.prize = prize;
        }

        public String host() { return host; }
        public String prize() { return prize; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }

    public static final class Enter extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final UUID player;
        private final String name;

        public Enter(UUID player, String name) {
            this.player = player;
            this.name = name;
        }

        public UUID player() { return player; }
        public String name() { return name; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }

    public static final class Leave extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final UUID player;
        private final String name;

        public Leave(UUID player, String name) {
            this.player = player;
            this.name = name;
        }

        public UUID player() { return player; }
        public String name() { return name; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }

    /** Entries are locked. */
    public static final class Lock extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final int entries;

        public Lock(int entries) {
            this.entries = entries;
        }

        public int entries() { return entries; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }

    /** The wheel started spinning. */
    public static final class Spin extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final String centerPiece;

        public Spin(String centerPiece) {
            this.centerPiece = centerPiece;
        }

        public String centerPiece() { return centerPiece; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }

    /** A winner was picked (real giveaways only). */
    public static final class Win extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final UUID winner;
        private final String name;
        private final String prize;
        private final boolean online;

        public Win(UUID winner, String name, String prize, boolean online) {
            this.winner = winner;
            this.name = name;
            this.prize = prize;
            this.online = online;
        }

        public UUID winner() { return winner; }
        public String name() { return name; }
        public String prize() { return prize; }
        public boolean online() { return online; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }

    /** An admin changed a win/lose setting (enable, disable or set). value = "enabled", "disabled" or the new value. */
    public static final class SettingChange extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final String setting;
        private final String value;
        private final String changedBy;

        public SettingChange(String setting, String value, String changedBy) {
            this.setting = setting;
            this.value = value;
            this.changedBy = changedBy;
        }

        public String setting() { return setting; }
        public String value() { return value; }
        public String changedBy() { return changedBy; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }
}
