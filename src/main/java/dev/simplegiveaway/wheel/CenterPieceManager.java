/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Loads the center pieces from config.yml and picks one completely at random each spin, weighted so
 * mob heads come up less often than blocks.
 */
public final class CenterPieceManager {
    private final SimpleGiveawayPlugin plugin;
    private final Map<String, CenterPiece> pieces = new LinkedHashMap<>();
    private String forced = "random"; // /giveaway block <name> (until restart or reload)

    public CenterPieceManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        pieces.clear();
        ConfigurationSection root = plugin.configs().config().getConfigurationSection("center-pieces");
        if (root == null) {
            return;
        }
        for (String raw : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(raw);
            if (s == null || !s.getBoolean("enabled", true)) {
                continue;
            }
            String key = normalize(raw);
            MobType mob = MobType.parse(s.getString("mob", ""));
            Material block = null;
            if (mob == null) {
                block = Material.matchMaterial(String.valueOf(s.getString("block", "")));
                if (block == null || !block.isItem()) {
                    plugin.getLogger().warning("center-pieces." + raw + ": needs a valid 'block:' or 'mob:' - skipped");
                    continue;
                }
            }
            double weight = Math.max(0, s.getDouble("weight", mob == null ? 20 : 4));
            if (weight <= 0) {
                continue;
            }
            pieces.put(key, new CenterPiece(key, block, mob, s.getString("texture", ""), weight,
                    Math.max(0.2, s.getDouble("scale", 1.0)),
                    String.valueOf(s.getString("hop-sound", "")), String.valueOf(s.getString("lock-sound", ""))));
        }
        forced = "random";
    }

    public List<String> keys() {
        return new ArrayList<>(pieces.keySet());
    }

    public CenterPiece get(String key) {
        return pieces.get(normalize(key));
    }

    public String forced() {
        return forced;
    }

    /** "random", "none" or a piece key. Returns false if unknown. */
    public boolean force(String key) {
        String k = normalize(key);
        if (k.equals("random") || k.equals("none") || pieces.containsKey(k)) {
            forced = k;
            return true;
        }
        return false;
    }

    /** Picks the piece for a spin: an override (test), the forced setting, or a weighted random pick. */
    public CenterPiece choose(String override) {
        String k = override != null ? normalize(override) : forced;
        if (k.equals("none")) {
            return null;
        }
        if (!k.equals("random") && pieces.containsKey(k)) {
            return pieces.get(k);
        }
        double total = 0;
        for (CenterPiece p : pieces.values()) {
            total += p.weight();
        }
        if (total <= 0) {
            return null;
        }
        double roll = ThreadLocalRandom.current().nextDouble(total);
        for (CenterPiece p : pieces.values()) {
            roll -= p.weight();
            if (roll < 0) {
                return p;
            }
        }
        return pieces.values().iterator().next();
    }

    /** The item worn by the invisible stand in the middle of the wheel. */
    public ItemStack item(CenterPiece piece) {
        if (piece.isMob()) {
            return plugin.heads().textured(piece.texture(), piece.key());
        }
        return new ItemStack(piece.block());
    }

    /** Chance of each piece, for /giveaway block. */
    public String odds() {
        double total = 0;
        for (CenterPiece p : pieces.values()) {
            total += p.weight();
        }
        List<String> parts = new ArrayList<>();
        for (CenterPiece p : pieces.values()) {
            parts.add(p.key() + " " + Math.round(p.weight() / Math.max(0.0001, total) * 1000) / 10.0 + "%");
        }
        return String.join(", ", parts);
    }

    public static String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
    }
}
