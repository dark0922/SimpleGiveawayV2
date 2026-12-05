/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import java.util.Locale;

/** The mob heads that can sit in the middle of the wheel. Each one is hard-locked to its own beam. */
public enum MobType {
    WARDEN, BLAZE, ENDERMAN, VILLAGER, ELDER_GUARDIAN;

    public static MobType parse(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String k = s.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (k.equals("ELDERGUARDIAN")) {
            k = "ELDER_GUARDIAN";
        }
        try {
            return valueOf(k);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
