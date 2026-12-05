/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.core;

/** Every state a giveaway can be in. The Session Manager is the only place that changes it. */
public enum Phase {
    /** No giveaway running. */
    IDLE("Idle"),
    /** /gstart ran: players can enter and leave. */
    OPEN("Open"),
    /** /gclose ran: 3-2-1 countdown, entries are still open. */
    COUNTDOWN("Closing"),
    /** Entries are locked; short pause before the wheel appears. */
    LOCKED("Locked"),
    /** The wheel is spinning. */
    SPINNING("Spinning"),
    /** Winner announced; effects are playing. */
    FINISHED("Finished");

    private final String label;

    Phase(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Players may join or leave in these phases. */
    public boolean entriesOpen() {
        return this == OPEN || this == COUNTDOWN;
    }
}
