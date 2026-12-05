/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.effects;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /giveaway set <setting> <value>: one sound, one particle and one Minecraft effect for the winner and
 * one of each for everyone else. Values are checked, then saved (sounds to sounds.yml, the rest to config.yml).
 * All of them run for the same time: effects.duration-seconds, the winning sequence.
 */
public final class SettingsManager {
    public static final List<String> SETTINGS = List.of("win-sound", "lose-sound", "win-particle", "lose-particle",
            "win-effects", "lose-effects");

    private final SimpleGiveawayPlugin plugin;

    public SettingsManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public static String normalize(String s) {
        String k = s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (k.startsWith("loose-")) {
            k = "lose-" + k.substring(6);
        }
        if (k.equals("win-effect")) {
            k = "win-effects";
        } else if (k.equals("lose-effect")) {
            k = "lose-effects";
        }
        return k;
    }

    /** Current value, for "/giveaway set <setting>" without a value. */
    public String current(String setting) {
        return switch (setting) {
            case "win-sound" -> plugin.configs().sounds().getString("sounds.win.sound", "");
            case "lose-sound" -> plugin.configs().sounds().getString("sounds.lose.sound", "");
            case "win-particle" -> plugin.getConfig().getString("effects.win-particle", "");
            case "lose-particle" -> plugin.getConfig().getString("effects.lose-particle", "");
            case "win-effects" -> plugin.getConfig().getString("effects.win-effect", "");
            case "lose-effects" -> plugin.getConfig().getString("effects.lose-effect", "");
            default -> "";
        };
    }

    /** Validates and saves. Returns the saved value, or null if the value isn't valid. */
    public String set(String setting, String value, String level) {
        String v = value.trim().toLowerCase(Locale.ROOT);
        switch (setting) {
            case "win-sound", "lose-sound" -> {
                String key = v.startsWith("minecraft:") ? v.substring(10) : v;
                if (!v.contains(":") || v.startsWith("minecraft:")) {
                    if (Registry.SOUNDS.get(NamespacedKey.minecraft(key)) == null) {
                        return null;
                    }
                }
                String path = setting.equals("win-sound") ? "sounds.win.sound" : "sounds.lose.sound";
                plugin.configs().sounds().set(path, key);
                plugin.configs().saveSounds();
                return key;
            }
            case "win-particle", "lose-particle" -> {
                Particle p = EffectsManager.particle(v);
                if (p == null) {
                    return null;
                }
                plugin.getConfig().set("effects." + setting, p.name());
                plugin.saveConfig();
                return p.name();
            }
            case "win-effects", "lose-effects" -> {
                String key = v.startsWith("minecraft:") ? v.substring(10) : v;
                PotionEffectType type = Registry.EFFECT.get(NamespacedKey.minecraft(key));
                if (type == null) {
                    return null;
                }
                int lvl = 0;
                if (level != null) {
                    try {
                        lvl = Math.max(0, Math.min(9, Integer.parseInt(level) - 1)); // players type 1 for level I
                    } catch (NumberFormatException ignored) {
                        // level I
                    }
                }
                String saved = key.toUpperCase(Locale.ROOT) + ":" + lvl;
                plugin.getConfig().set(setting.equals("win-effects") ? "effects.win-effect" : "effects.lose-effect", saved);
                plugin.saveConfig();
                return key.toUpperCase(Locale.ROOT) + " " + (lvl + 1);
            }
            default -> {
                return null;
            }
        }
    }

    /** Tab suggestions for each setting. */
    @SuppressWarnings("deprecation")
    public List<String> options(String setting) {
        List<String> out = new ArrayList<>();
        switch (setting) {
            case "win-sound", "lose-sound" -> {
                for (Sound s : Registry.SOUNDS) {
                    out.add(s.getKey().getKey());
                }
            }
            case "win-particle", "lose-particle" -> {
                for (Particle p : Particle.values()) {
                    if (p.getDataType() == Void.class) {
                        out.add(p.name().toLowerCase(Locale.ROOT));
                    }
                }
            }
            case "win-effects", "lose-effects" -> {
                for (PotionEffectType t : Registry.EFFECT) {
                    out.add(t.getKey().getKey());
                }
            }
            default -> { }
        }
        return out;
    }
}
