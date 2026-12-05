/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.listeners;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.api.GiveawayEvents;
import dev.simplegiveaway.effects.ToggleManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Reacts to every win/lose setting change (enable, disable, set):
 *  - logs it to the console
 *  - tells the other online admins who changed what
 *  - if something is disabled while a winning sequence is running, that part stops right away
 */
public final class SettingsListener implements Listener {
    private final SimpleGiveawayPlugin plugin;

    public SettingsListener(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onChange(GiveawayEvents.SettingChange event) {
        plugin.getLogger().info(event.changedBy() + " changed " + event.setting() + " to " + event.value());

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.roles().isAdmin(p) && !p.getName().equals(event.changedBy())) {
                plugin.messages().send(p, "setting-changed-staff", "player", event.changedBy(),
                        "setting", event.setting(), "value", event.value());
            }
        }

        if ("disabled".equals(event.value()) && plugin.winSequence().running()) {
            ToggleManager.Feature feature = ToggleManager.Feature.parse(event.setting());
            if (feature != null) {
                plugin.winSequence().stop(feature);
            }
        }
    }
}
