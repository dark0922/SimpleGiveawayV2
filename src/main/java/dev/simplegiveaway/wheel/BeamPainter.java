/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import org.bukkit.Location;

/** Draws one frame of a beam from the center piece to a head. Called every tick while the beam is on. */
public interface BeamPainter {
    /**
     * @param from center of the wheel
     * @param to   center of the target head
     * @param age  ticks since the beam last moved to a new head
     */
    void draw(Location from, Location to, int age);

    /** Name shown in /giveaway test reports. */
    String name();
}
