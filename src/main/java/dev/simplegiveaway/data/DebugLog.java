/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.data;

import dev.simplegiveaway.SimpleGiveawayPlugin;

/** Extra console logging for troubleshooting (debug: true in config.yml). */
public final class DebugLog {
    private final SimpleGiveawayPlugin plugin;

    public DebugLog(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public void log(String line) {
        if (plugin.getConfig().getBoolean("debug", false)) {
            plugin.getLogger().info("[debug] " + line);
        }
    }
}
