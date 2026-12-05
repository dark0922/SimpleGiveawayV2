/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Sizes the wheel to the number of heads so they are always evenly spaced:
 *  - up to 20 heads: one ring, radius 7
 *  - 21 to 40 heads: one ring that grows from radius 7 up to 12
 *  - 41+ heads: outer ring (radius 12) holds 40, an inner ring (radius 8) holds the rest
 * Heads auto-size from the gap between neighbours, so past about 65 they get slightly smaller.
 */
public final class WheelLayout {
    public record Ring(double radius, int slots, int direction) { }

    private WheelLayout() {
    }

    public static List<Ring> rings(FileConfiguration cfg, int heads) {
        String p = "wheel.layout.";
        int singleMax = Math.max(3, cfg.getInt(p + "single-ring-max", 20));
        int growMax = Math.max(singleMax + 1, cfg.getInt(p + "grow-max", 40));
        double base = cfg.getDouble(p + "base-radius", 7.0);
        double max = Math.max(base, cfg.getDouble(p + "max-radius", 12.0));
        double inner = Math.min(max - 1.5, cfg.getDouble(p + "inner-radius", 8.0));
        boolean innerOpposite = cfg.getBoolean(p + "inner-spins-opposite", true);

        List<Ring> out = new ArrayList<>();
        if (heads <= singleMax) {
            out.add(new Ring(base, heads, 1));
        } else if (heads <= growMax) {
            double t = (heads - singleMax) / (double) (growMax - singleMax);
            out.add(new Ring(base + (max - base) * t, heads, 1));
        } else {
            out.add(new Ring(max, growMax, 1));
            out.add(new Ring(inner, heads - growMax, innerOpposite ? -1 : 1));
        }
        return out;
    }
}
