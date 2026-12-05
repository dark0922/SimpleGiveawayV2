/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.core;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;

/**
 * Owns every named timer (auto-close, countdown, lock delay, HUD, spin ambience...) so they can be
 * cancelled one by one or all at once. Starting a timer with a name that is already running replaces it.
 */
public final class TimerManager {
    public static final String AUTO_CLOSE = "auto-close";
    public static final String AUTO_CANCEL = "auto-cancel";
    public static final String COUNTDOWN = "countdown";
    public static final String LOCK_DELAY = "lock-delay";
    public static final String HUD = "hud";
    public static final String AMBIENCE = "ambience";
    public static final String AUTO_CLOSE_WARNING = "auto-close-warning";

    private final SimpleGiveawayPlugin plugin;
    private final Map<String, BukkitTask> tasks = new HashMap<>();

    public TimerManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public void later(String name, long delayTicks, Runnable action) {
        cancel(name);
        tasks.put(name, Bukkit.getScheduler().runTaskLater(plugin, () -> {
            tasks.remove(name);
            action.run();
        }, Math.max(1L, delayTicks)));
    }

    public void repeat(String name, long delayTicks, long periodTicks, Runnable action) {
        cancel(name);
        tasks.put(name, Bukkit.getScheduler().runTaskTimer(plugin, action, Math.max(0L, delayTicks), Math.max(1L, periodTicks)));
    }

    public boolean running(String name) {
        BukkitTask task = tasks.get(name);
        return task != null && !task.isCancelled();
    }

    public void cancel(String name) {
        BukkitTask task = tasks.remove(name);
        if (task != null) {
            task.cancel();
        }
    }

    /** Cancels the giveaway timers (everything except the wheel's own animation, which the wheel owns). */
    public void cancelAll() {
        for (BukkitTask task : tasks.values()) {
            task.cancel();
        }
        tasks.clear();
    }
}
