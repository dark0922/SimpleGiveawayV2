/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.effects;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.SoundCategory;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Collection;

/**
 * Every sound is set in sounds.yml: any Minecraft sound name, with volume and pitch. An empty sound
 * turns that one off; "enabled: false" at the top turns all of them off.
 */
public final class SoundManager {
    private final SimpleGiveawayPlugin plugin;

    public SoundManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    private ConfigurationSection section(String key) {
        if (!plugin.configs().sounds().getBoolean("enabled", true)) {
            return null;
        }
        ConfigurationSection s = plugin.configs().sounds().getConfigurationSection("sounds." + key);
        if (s == null) {
            return null;
        }
        String sound = s.getString("sound", "");
        return sound == null || sound.isBlank() ? null : s;
    }

    public void play(Player p, String key) {
        play(p, key, Float.NaN);
    }

    /** pitch = NaN uses the configured pitch. */
    public void play(Player p, String key, float pitch) {
        ConfigurationSection s = section(key);
        if (s == null || p == null) {
            return;
        }
        float vol = (float) s.getDouble("volume", 1.0);
        float pit = Float.isNaN(pitch) ? (float) s.getDouble("pitch", 1.0) : pitch;
        p.playSound(p.getLocation(), String.valueOf(s.getString("sound")), SoundCategory.MASTER, vol, pit);
    }

    public void playAll(Collection<Player> players, String key) {
        playAll(players, key, Float.NaN);
    }

    public void playAll(Collection<Player> players, String key, float pitch) {
        if (section(key) == null) {
            return;
        }
        for (Player p : players) {
            play(p, key, pitch);
        }
    }

    /** Configured pitch of a sound (used for pitch ramps). */
    public float basePitch(String key) {
        ConfigurationSection s = section(key);
        return s == null ? 1f : (float) s.getDouble("pitch", 1.0);
    }

    public int interval(String key, int fallback) {
        ConfigurationSection s = plugin.configs().sounds().getConfigurationSection("sounds." + key);
        return s == null ? fallback : Math.max(1, s.getInt("interval-ticks", fallback));
    }

    public boolean has(String key) {
        return section(key) != null;
    }
}
