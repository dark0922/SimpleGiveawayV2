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
