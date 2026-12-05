/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import org.bukkit.Material;

/**
 * One entry of "center-pieces:" in config.yml: a block (gold, diamond, beacon, emerald) that fires a
 * random library beam, or a mob head that is hard-locked to its own beam.
 *
 * @param mob     null for blocks
 * @param texture skin texture for mob heads (hash, URL or base64)
 * @param weight  chance weight (blocks 20, mob heads 4 by default = 80% / 20%)
 */
public record CenterPiece(String key, Material block, MobType mob, String texture, double weight, double scale,
                          String hopSound, String lockSound) {

    public boolean isMob() {
        return mob != null;
    }
}
