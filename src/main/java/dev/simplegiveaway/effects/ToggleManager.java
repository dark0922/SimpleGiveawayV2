/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.effects;

import dev.simplegiveaway.SimpleGiveawayPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * On/off switches for the wheel and player effects. Changed with /giveaway enable|disable <feature>,
 * saved to config.yml (toggles:) so they survive restarts, and shown in every /gtest report.
 */
public final class ToggleManager {
    public enum Feature {
        WIN_SOUND("win-sound", "Win Sound"),
        LOSE_SOUND("lose-sound", "Lose Sound"),
        WIN_PARTICLE("win-particle", "Win Particle"),
        LOSE_PARTICLE("lose-particle", "Lose Particle"),
        WIN_EFFECTS("win-effects", "Win Effects"),
        LOSE_EFFECTS("lose-effects", "Lose Effects"),
        FIREWORKS("fireworks", "Fireworks");

        private final String key;
        private final String label;

        Feature(String key, String label) {
            this.key = key;
            this.label = label;
        }

        public String key() {
            return key;
        }

        public String label() {
            return label;
        }

        public static Feature parse(String s) {
            if (s == null) {
                return null;
            }
            String k = s.trim().toLowerCase(Locale.ROOT).replace('_', '-');
            if (k.startsWith("loose-")) {
                k = "lose-" + k.substring(6);
            }
            for (Feature f : values()) {
                if (f.key.equals(k)) {
                    return f;
                }
            }
            return null;
        }
    }

    private final SimpleGiveawayPlugin plugin;

    public ToggleManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean on(Feature f) {
        return plugin.getConfig().getBoolean("toggles." + f.key(), true);
    }

    /** Turns a feature on or off right away and saves it. */
    public void set(Feature f, boolean value) {
        plugin.getConfig().set("toggles." + f.key(), value);
        plugin.saveConfig();
    }

    public List<String> keys() {
        List<String> out = new ArrayList<>();
        for (Feature f : Feature.values()) {
            out.add(f.key());
        }
        return out;
    }

    /**
     * "Win Sound: Enabled, Lose Sound: Disabled, ..." as MiniMessage for the /gtest report and
     * /giveaway toggles. Enabled is lime, Disabled is light red (set in messages.yml).
     */
    public String summary() {
        String on = plugin.messages().raw("toggle-state-enabled");
        String off = plugin.messages().raw("toggle-state-disabled");
        String label = plugin.messages().raw("toggle-label");
        List<String> parts = new ArrayList<>();
        for (Feature f : Feature.values()) {
            parts.add(label.replace("%name%", f.label()) + (on(f) ? on : off));
        }
        return String.join(plugin.messages().raw("toggle-separator"), parts);
    }
}
