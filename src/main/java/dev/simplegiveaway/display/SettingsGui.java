/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.display;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.api.GiveawayEvents;
import dev.simplegiveaway.effects.ToggleManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * /giveaway settings: a chest menu with one dye per wheel feature. Lime dye = on, red dye = off; clicking
 * flips it and saves it. While a giveaway, test or wheel is active it opens view-only (no changes).
 * Clicks are handled by the SettingsGuiListener.
 */
public final class SettingsGui implements InventoryHolder {
    private static final int SIZE = 27;
    // middle row: slots 10..16 hold the 7 features in order
    private static final int FIRST_SLOT = 10;

    private final SimpleGiveawayPlugin plugin;
    private final Inventory inventory;

    private SettingsGui(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
        this.inventory = Bukkit.createInventory(this, SIZE, plugin.messages().parse(plugin.messages().raw("settings-gui.title")));
        draw();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /**
     * Opens the menu. While a giveaway, test or wheel is active it opens view-only: you can see every
     * setting, but clicks don't change anything.
     */
    public static void open(SimpleGiveawayPlugin plugin, Player player) {
        player.openInventory(new SettingsGui(plugin).getInventory());
        if (locked(plugin)) {
            plugin.messages().send(player, "settings-view-only");
        }
    }

    /** Same hard lock as before: no changes while a giveaway, test, wheel or winning sequence is active. */
    public static boolean locked(SimpleGiveawayPlugin plugin) {
        return plugin.sessions().running() || plugin.locks().busy() || plugin.winSequence().running();
    }

    private void draw() {
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, "<gray> ", List.of());
        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, filler);
        }
        ToggleManager.Feature[] features = ToggleManager.Feature.values();
        for (int i = 0; i < features.length; i++) {
            inventory.setItem(FIRST_SLOT + i, featureItem(features[i]));
        }
    }

    private ItemStack featureItem(ToggleManager.Feature f) {
        boolean on = plugin.toggles().on(f);
        Messages m = plugin.messages();
        String name = m.raw(on ? "settings-gui.name-on" : "settings-gui.name-off").replace("%feature%", f.label());
        List<String> lore = new ArrayList<>();
        lore.add(m.raw(on ? "settings-gui.status-on" : "settings-gui.status-off"));
        // features with a pickable type (everything but fireworks): show what it's set to and how to change it
        if (dev.simplegiveaway.effects.SettingsManager.SETTINGS.contains(f.key())) {
            lore.add(m.raw("settings-gui.current").replace("%value%", pretty(plugin.settings().current(f.key()))));
            lore.add(m.raw("settings-gui.change").replace("%setting%", f.key()));
        }
        lore.add("");
        lore.add(locked(plugin) ? m.raw("settings-gui.locked") : m.raw(on ? "settings-gui.click-off" : "settings-gui.click-on"));
        return item(on ? Material.LIME_DYE : Material.RED_DYE, name, lore);
    }

    /** "GLOWING:0" -> "GLOWING 1"; anything else as it is; empty -> "none". */
    private static String pretty(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        String v = value.replace("<", "").replace(">", "");
        int colon = v.lastIndexOf(':');
        if (colon > 0 && v.substring(colon + 1).matches("\\d+")) {
            return v.substring(0, colon) + " " + (Integer.parseInt(v.substring(colon + 1)) + 1);
        }
        return v;
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.messages().parse("<!italic>" + name));
            List<Component> lines = new ArrayList<>();
            for (String line : lore) {
                lines.add(plugin.messages().parse("<!italic>" + line));
            }
            meta.lore(lines);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /** A click on one of the dyes: flip that feature, save it, redraw. */
    public void click(Player player, int slot) {
        int index = slot - FIRST_SLOT;
        ToggleManager.Feature[] features = ToggleManager.Feature.values();
        if (index < 0 || index >= features.length) {
            return;
        }
        if (locked(plugin)) { // view-only while a giveaway or wheel is active
            plugin.messages().send(player, "settings-view-only");
            return;
        }
        ToggleManager.Feature f = features[index];
        boolean now = !plugin.toggles().on(f);
        plugin.toggles().set(f, now);
        inventory.setItem(slot, featureItem(f));
        plugin.sounds().play(player, now ? "settings-on" : "settings-off");
        Bukkit.getPluginManager().callEvent(new GiveawayEvents.SettingChange(f.key(), now ? "enabled" : "disabled", player.getName()));
    }
}
