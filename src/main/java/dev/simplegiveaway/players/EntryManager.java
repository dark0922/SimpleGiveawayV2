/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.players;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.api.GiveawayEvents;
import dev.simplegiveaway.core.Phase;
import dev.simplegiveaway.core.Session;
import dev.simplegiveaway.platform.Bedrock;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Join and leave on one entrant list, with the spam guard. */
public final class EntryManager {
    private final SimpleGiveawayPlugin plugin;
    private final Map<UUID, Long> lastToggle = new HashMap<>();

    public EntryManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public void enter(Player player) {
        Session session = plugin.sessions().session();
        Phase phase = plugin.sessions().phase();
        if (session == null || session.test()) {
            plugin.messages().send(player, "no-giveaway");
            return;
        }
        if (!phase.entriesOpen()) {
            plugin.messages().send(player, "entries-locked");
            return;
        }
        UUID id = player.getUniqueId();
        if (session.isHost(id)) {
            plugin.messages().send(player, "host-cannot-enter");
            return;
        }
        if (session.hasEntered(id)) {
            plugin.messages().send(player, "already-entered");
            return;
        }
        if (spamBlocked(player)) {
            return;
        }
        Entrant joined = new Entrant(id, player.getName(), Bedrock.isBedrock(id));
        session.entriesMap().put(id, joined);
        if (phase == Phase.COUNTDOWN) {
            plugin.heads().prefetch(List.of(joined)); // joined late: start loading the skin now
        }
        plugin.messages().send(player, "entered", "count", String.valueOf(session.count()));
        plugin.sounds().play(player, "enter");
        plugin.recovery().saveActive(session);
        plugin.hud().refresh();
        Bukkit.getPluginManager().callEvent(new GiveawayEvents.Enter(player.getUniqueId(), player.getName()));
    }

    public void leave(Player player) {
        Session session = plugin.sessions().session();
        if (session == null || session.test()) {
            plugin.messages().send(player, "no-giveaway");
            return;
        }
        if (!plugin.sessions().phase().entriesOpen()) {
            plugin.messages().send(player, "entries-locked");
            return;
        }
        if (!session.hasEntered(player.getUniqueId())) {
            plugin.messages().send(player, "not-entered");
            return;
        }
        if (spamBlocked(player)) {
            return;
        }
        session.entriesMap().remove(player.getUniqueId());
        plugin.messages().send(player, "left");
        plugin.recovery().saveActive(session);
        plugin.hud().refresh();
        player.sendActionBar(net.kyori.adventure.text.Component.empty());
        Bukkit.getPluginManager().callEvent(new GiveawayEvents.Leave(player.getUniqueId(), player.getName()));
    }

    /** Staff: take someone out of the giveaway (before entries lock). */
    public void remove(CommandSender sender, String name) {
        Session session = plugin.sessions().session();
        if (session == null || session.test()) {
            plugin.messages().send(sender, "no-giveaway");
            return;
        }
        if (!plugin.roles().canControl(sender)) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        if (!plugin.sessions().phase().entriesOpen()) {
            plugin.messages().send(sender, "entries-locked");
            return;
        }
        for (Entrant e : new ArrayList<>(session.entries())) {
            if (e.name().equalsIgnoreCase(name) || displayName(e).equalsIgnoreCase(name)) {
                session.entriesMap().remove(e.uuid());
                plugin.recovery().saveActive(session);
                plugin.hud().refresh();
                plugin.messages().send(sender, "removed", "player", displayName(e));
                return;
            }
        }
        plugin.messages().send(sender, "unknown-player", "player", name);
    }

    /** 3-second (configurable) delay between enter and leave, per player. */
    private boolean spamBlocked(Player player) {
        long cooldown = Math.round(plugin.configs().config().getDouble("settings.enter-leave-cooldown-seconds", 3.0) * 1000);
        if (cooldown <= 0 || plugin.roles().isAdmin(player)) {
            return false;
        }
        long now = System.currentTimeMillis();
        Long last = lastToggle.get(player.getUniqueId());
        if (last != null && now - last < cooldown) {
            long left = Math.max(1, (cooldown - (now - last) + 999) / 1000);
            plugin.messages().send(player, "slow-down", "seconds", String.valueOf(left));
            return true;
        }
        lastToggle.put(player.getUniqueId(), now);
        return false;
    }

    public void clearCooldowns() {
        lastToggle.clear();
    }

    /** Bedrock names lose their Floodgate prefix (e.g. ".Steve" -> "Steve") in announcements. */
    public String displayName(Entrant e) {
        String name = e.name();
        String prefix = plugin.configs().config().getString("settings.bedrock-prefix", ".");
        if (e.bedrock() && prefix != null && !prefix.isEmpty() && name.startsWith(prefix)) {
            name = name.substring(prefix.length());
        }
        return name;
    }

    public List<String> names() {
        Session session = plugin.sessions().session();
        if (session == null) {
            return List.of();
        }
        return session.entries().stream().map(this::displayName).collect(Collectors.toList());
    }
}
