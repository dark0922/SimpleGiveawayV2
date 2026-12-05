/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.command;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.api.GiveawayEvents;
import dev.simplegiveaway.effects.SettingsManager;
import dev.simplegiveaway.effects.ToggleManager;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * The win/lose effect commands (admin only):
 *   /giveaway toggles                          what's enabled and disabled
 *   /giveaway enable|disable <option>          win-sound, lose-sound, win-particle, lose-particle,
 *                                              win-effects, lose-effects, fireworks
 *   /giveaway set <option> <value> [level]     pick the sound, particle or effect
 * enable / disable / set are hard-locked while a giveaway, test or wheel is active.
 * Every change fires GiveawayEvents.SettingChange, which the SettingsListener handles.
 */
final class EffectsCommands {
    private final SimpleGiveawayPlugin plugin;

    EffectsCommands(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    /** Returns true if it handled the subcommand. */
    boolean handle(CommandSender sender, String sub, String[] args) {
        switch (sub) {
            case "toggles" -> {
                if (allowed(sender)) {
                    showToggles(sender);
                }
            }
            case "enable", "disable" -> {
                if (allowed(sender) && unlocked(sender)) {
                    toggle(sender, sub.equals("enable"), args);
                }
            }
            case "set" -> {
                if (allowed(sender) && unlocked(sender)) {
                    set(sender, args);
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private boolean allowed(CommandSender sender) {
        if (plugin.roles().isAdmin(sender)) {
            return true;
        }
        plugin.messages().send(sender, "no-permission");
        return false;
    }

    /**
     * Hard lock: settings can only change when no wheel is active. Blocked from the moment a giveaway or
     * test starts until the wheel is gone and the winning sequence has ended. /giveaway toggles still works.
     */
    private boolean unlocked(CommandSender sender) {
        if (plugin.sessions().running() || plugin.locks().busy() || plugin.winSequence().running()) {
            plugin.messages().send(sender, "settings-locked");
            return false;
        }
        return true;
    }

    private void showToggles(CommandSender sender) {
        String text = plugin.messages().raw("toggle-list").replace("%toggles%", plugin.toggles().summary());
        sender.sendMessage(plugin.messages().parse(text));
    }

    private void toggle(CommandSender sender, boolean on, String[] args) {
        if (args.length == 0) {
            showToggles(sender);
            plugin.messages().send(sender, "usage", "usage", "/giveaway " + (on ? "enable" : "disable") + " <"
                    + String.join("|", plugin.toggles().keys()) + ">");
            return;
        }
        ToggleManager.Feature f = ToggleManager.Feature.parse(args[0]);
        if (f == null) {
            plugin.messages().send(sender, "toggle-unknown", "feature", args[0], "features", String.join(", ", plugin.toggles().keys()));
            return;
        }
        plugin.toggles().set(f, on);
        plugin.messages().send(sender, on ? "toggle-enabled" : "toggle-disabled", "feature", f.label());
        Bukkit.getPluginManager().callEvent(new GiveawayEvents.SettingChange(f.key(), on ? "enabled" : "disabled", sender.getName()));
    }

    private void set(CommandSender sender, String[] args) {
        if (args.length == 0) {
            plugin.messages().send(sender, "usage", "usage", "/giveaway set <" + String.join("|", SettingsManager.SETTINGS) + "> <value>");
            return;
        }
        String setting = SettingsManager.normalize(args[0]);
        if (!SettingsManager.SETTINGS.contains(setting)) {
            plugin.messages().send(sender, "set-unknown", "setting", args[0], "settings", String.join(", ", SettingsManager.SETTINGS));
            return;
        }
        if (args.length == 1) {
            plugin.messages().send(sender, "set-current", "setting", setting, "value", plugin.settings().current(setting));
            return;
        }
        String saved = plugin.settings().set(setting, args[1], args.length > 2 ? args[2] : null);
        if (saved == null) {
            plugin.messages().send(sender, "set-invalid", "setting", setting, "value", args[1]);
            return;
        }
        plugin.messages().send(sender, "set-done", "setting", setting, "value", saved);
        Bukkit.getPluginManager().callEvent(new GiveawayEvents.SettingChange(setting, saved, sender.getName()));
    }

    /** Tab completion for the effect commands (null = not one of them). */
    List<String> complete(CommandSender sender, String sub, String[] args) {
        if (!plugin.roles().isAdmin(sender)) {
            return List.of();
        }
        return switch (sub) {
            case "enable", "disable" -> args.length == 2 ? plugin.toggles().keys() : List.of();
            case "set" -> {
                if (args.length == 2) {
                    yield SettingsManager.SETTINGS;
                }
                String setting = SettingsManager.normalize(args[1]);
                if (args.length == 3) {
                    yield plugin.settings().options(setting);
                }
                yield args.length == 4 && setting.endsWith("effects") ? List.of("1", "2", "3") : List.of();
            }
            case "toggles" -> List.of();
            default -> null;
        };
    }
}
