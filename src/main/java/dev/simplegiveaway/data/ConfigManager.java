/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.data;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads config.yml, messages.yml, sounds.yml and announcements.yml and keeps them up to date:
 * missing settings are added on startup (so files never have to be deleted after an update), and
 * numbers far from their default are reported. A V1 config.yml is backed up and replaced.
 *
 * Reload safeguard: every file is test-loaded first; if any has a YAML error, nothing is reloaded and
 * the plugin keeps its last working settings.
 */
public final class ConfigManager {
    public static final int CONFIG_VERSION = 200;
    private static final String[] EXTRA = {"messages.yml", "sounds.yml", "announcements.yml"};
    private static final List<String> WATCHED = List.of(
            "wheel.layout.base-radius", "wheel.layout.max-radius", "wheel.distance", "wheel.center-size",
            "wheel.head-size", "settings.spin-seconds", "settings.auto-close-minutes", "effects.beam-seconds");

    private final SimpleGiveawayPlugin plugin;
    private FileConfiguration messages;
    private FileConfiguration sounds;
    private FileConfiguration announcements;

    public ConfigManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public FileConfiguration config() {
        return plugin.getConfig();
    }

    public FileConfiguration messages() {
        return messages;
    }

    public FileConfiguration sounds() {
        return sounds;
    }

    public FileConfiguration announcements() {
        return announcements;
    }

    public void saveSounds() {
        try {
            sounds.save(new File(plugin.getDataFolder(), "sounds.yml"));
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save sounds.yml: " + e.getMessage());
        }
    }

    /** First load at startup. Returns notes for the console. */
    public List<String> loadAll() {
        List<String> notes = new ArrayList<>();
        replaceV1Config(notes);
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        if (fillMissing(plugin.getConfig(), plugin.getConfig().getDefaults())) {
            plugin.saveConfig();
            notes.add("Added missing settings to config.yml");
        }
        messages = loadExtra("messages.yml", notes);
        sounds = loadExtra("sounds.yml", notes);
        announcements = loadExtra("announcements.yml", notes);
        notes.addAll(warnings());
        return notes;
    }

    /**
     * /giveaway reload. Returns null on success, or the name of the broken file and the error. On
     * failure nothing changes.
     */
    public String reloadSafely() {
        File folder = plugin.getDataFolder();
        List<String> names = new ArrayList<>(List.of("config.yml"));
        names.addAll(List.of(EXTRA));
        for (String name : names) {
            File file = new File(folder, name);
            if (!file.exists()) {
                continue;
            }
            try {
                new YamlConfiguration().load(file);
            } catch (IOException | InvalidConfigurationException e) {
                String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage().split("\n")[0];
                return name + ": " + msg;
            }
        }
        List<String> notes = loadAll();
        for (String n : notes) {
            plugin.getLogger().info("[config] " + n);
        }
        return null;
    }

    private FileConfiguration loadExtra(String name, List<String> notes) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        InputStream in = plugin.getResource(name);
        if (in != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            yaml.setDefaults(defaults);
            boolean refreshed = refreshHelpMenu(name, yaml, defaults, notes);
            if (fillMissing(yaml, defaults) || refreshed) {
                try {
                    yaml.save(file);
                    notes.add("Added missing settings to " + name);
                } catch (IOException e) {
                    plugin.getLogger().warning("Could not save " + name + ": " + e.getMessage());
                }
            }
        }
        return yaml;
    }

    /**
     * The help menu's command list is one list, so new commands can't be "added as missing settings".
     * When the jar's help-menu.version is newer, the whole help-menu section is replaced with the new one.
     */
    private static boolean refreshHelpMenu(String name, YamlConfiguration yaml, YamlConfiguration defaults, List<String> notes) {
        if (!name.equals("messages.yml")) {
            return false;
        }
        int newest = defaults.getInt("help-menu.version", 0);
        if (yaml.getInt("help-menu.version", 0) >= newest) {
            return false;
        }
        yaml.set("help-menu", null);
        for (String key : defaults.getKeys(true)) {
            if (key.startsWith("help-menu.") && !defaults.isConfigurationSection(key)) {
                yaml.set(key, defaults.get(key));
            }
        }
        notes.add("Updated the /giveaway help menu in messages.yml with the new commands");
        return true;
    }

    private static boolean fillMissing(FileConfiguration target, Configuration defaults) {
        if (defaults == null) {
            return false;
        }
        boolean changed = false;
        for (String key : defaults.getKeys(true)) {
            if (!defaults.isConfigurationSection(key) && !target.contains(key, true)) {
                target.set(key, defaults.get(key));
                changed = true;
            }
        }
        return changed;
    }

    /** A V1 config (config-version below 200) has a different layout: back it up and start fresh. */
    private void replaceV1Config(List<String> notes) {
        File file = new File(plugin.getDataFolder(), "config.yml");
        if (!file.exists()) {
            return;
        }
        YamlConfiguration existing = YamlConfiguration.loadConfiguration(file);
        if (existing.getInt("config-version", 0) >= CONFIG_VERSION) {
            return;
        }
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"));
        File backup = new File(plugin.getDataFolder(), "config-v1-backup-" + stamp + ".yml");
        try {
            Files.move(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            notes.add("Found a V1 config.yml: moved it to " + backup.getName() + " and created a fresh V2 config");
        } catch (IOException e) {
            plugin.getLogger().warning("Could not back up the V1 config.yml: " + e.getMessage());
        }
    }

    public List<String> warnings() {
        List<String> out = new ArrayList<>();
        FileConfiguration cfg = plugin.getConfig();
        Configuration defaults = cfg.getDefaults();
        if (defaults == null) {
            return out;
        }
        for (String key : WATCHED) {
            if (!cfg.contains(key, true) || !defaults.isSet(key)) {
                continue;
            }
            double value = cfg.getDouble(key);
            double def = defaults.getDouble(key);
            if (def != 0 && Math.abs(value - def) / Math.abs(def) > 0.5) {
                out.add("Warning: " + key + " is " + value + " but the default is " + def + " (fine if intended)");
            }
        }
        return out;
    }
}
