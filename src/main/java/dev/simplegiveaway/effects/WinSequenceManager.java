/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.effects;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The winning sequence on players. When the winner is announced:
 *   winner          -> win sound, win particle, win effect
 *   everyone else   -> lose sound, lose particle, lose effect
 * One of each, switched by the ToggleManager and picked by the SettingsManager. Everything starts
 * together and ends at the same moment (effects.duration-seconds), or right away if an admin disables it.
 */
public final class WinSequenceManager {
    private final SimpleGiveawayPlugin plugin;
    // "win" / "lose" -> running particle tasks
    private final Map<String, List<BukkitTask>> particleTasks = new HashMap<>();
    // "win" / "lose" -> player -> effect given
    private final Map<String, Map<UUID, PotionEffectType>> givenEffects = new HashMap<>();
    private BukkitTask endTask;

    public WinSequenceManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    /** Winner gets the win set; every other participant gets the lose set; the host gets the fanfare. */
    public void start(Collection<Player> participants, UUID winner, Player host) {
        endAll(); // a previous sequence still running ends now
        for (Player p : participants) {
            apply(p, p.getUniqueId().equals(winner) ? "win" : "lose");
        }
        if (host != null && !participants.contains(host)) {
            plugin.sounds().play(host, "host-fanfare");
        }
        scheduleEnd(null);
    }

    /** /gtest: the entrants are fake, so the tester previews the win set, then the lose set. */
    public void preview(Player p) {
        endAll();
        apply(p, "win");
        scheduleEnd(() -> {
            if (p.isOnline()) {
                apply(p, "lose");
                scheduleEnd(null);
            }
        });
    }

    private void apply(Player p, String side) {
        ToggleManager t = plugin.toggles();
        boolean win = side.equals("win");
        if (t.on(win ? ToggleManager.Feature.WIN_SOUND : ToggleManager.Feature.LOSE_SOUND)) {
            plugin.sounds().play(p, side);
        }
        if (t.on(win ? ToggleManager.Feature.WIN_PARTICLE : ToggleManager.Feature.LOSE_PARTICLE)) {
            particle(p, side);
        }
        if (t.on(win ? ToggleManager.Feature.WIN_EFFECTS : ToggleManager.Feature.LOSE_EFFECTS)) {
            effect(p, side);
        }
    }

    public int durationTicks() {
        return (int) Math.max(20, Math.round(plugin.getConfig().getDouble("effects.duration-seconds", 4) * 20));
    }

    private void scheduleEnd(Runnable after) {
        if (endTask != null) {
            endTask.cancel();
        }
        endTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            endTask = null;
            endAll();
            if (after != null) {
                after.run();
            }
        }, durationTicks());
    }

    /** Stops every particle and removes every effect the plugin gave, in the same tick. */
    public void endAll() {
        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }
        stopParticles("win");
        stopParticles("lose");
        removeEffects("win");
        removeEffects("lose");
    }

    /** Called by the SettingsListener when an admin disables something mid-sequence. */
    public void stop(ToggleManager.Feature feature) {
        switch (feature) {
            case WIN_PARTICLE -> stopParticles("win");
            case LOSE_PARTICLE -> stopParticles("lose");
            case WIN_EFFECTS -> removeEffects("win");
            case LOSE_EFFECTS -> removeEffects("lose");
            default -> { } // sounds play once; fireworks are already in the air
        }
    }

    public boolean running() {
        return endTask != null;
    }

    private void stopParticles(String side) {
        List<BukkitTask> tasks = particleTasks.remove(side);
        if (tasks != null) {
            for (BukkitTask task : tasks) {
                task.cancel();
            }
        }
    }

    private void removeEffects(String side) {
        Map<UUID, PotionEffectType> given = givenEffects.remove(side);
        if (given == null) {
            return;
        }
        for (Map.Entry<UUID, PotionEffectType> e : given.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p != null) { // offline players: the effect runs out by itself a moment later
                p.removePotionEffect(e.getValue());
            }
        }
    }

    private void particle(Player p, String side) {
        Particle particle = EffectsManager.particle(plugin.getConfig().getString("effects." + side + "-particle", ""));
        if (particle == null) {
            return;
        }
        int amount = Math.max(1, plugin.getConfig().getInt("effects.particle-amount", 6));
        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!p.isOnline()) {
                    cancel();
                    return;
                }
                Location at = p.getLocation().add(0, 2.1, 0);
                p.getWorld().spawnParticle(particle, at, amount, 0.45, 0.35, 0.45, 0.01);
            }
        }.runTaskTimer(plugin, 0L, 5L);
        particleTasks.computeIfAbsent(side, k -> new ArrayList<>()).add(task);
    }

    /** The one Minecraft effect from effects.win-effect / effects.lose-effect, e.g. "GLOWING:0" (type:level). */
    private void effect(Player p, String side) {
        String entry = plugin.getConfig().getString("effects." + side + "-effect", "");
        if (entry == null || entry.isBlank()) {
            return;
        }
        String[] parts = entry.split(":");
        PotionEffectType type = Registry.EFFECT.get(NamespacedKey.minecraft(parts[0].trim().toLowerCase(Locale.ROOT)));
        if (type == null) {
            plugin.getLogger().warning("Unknown effect in effects." + side + "-effect: " + entry);
            return;
        }
        int level = 0;
        if (parts.length > 1) {
            try {
                level = Math.max(0, Math.min(9, Integer.parseInt(parts[1].trim())));
            } catch (NumberFormatException ignored) {
                // level I
            }
        }
        int ticks = durationTicks() + 40; // removed by endAll() on time; the extra is only a safety margin
        p.addPotionEffect(new PotionEffect(type, ticks, level, true, true, true));
        givenEffects.computeIfAbsent(side, k -> new HashMap<>()).put(p.getUniqueId(), type);
    }
}
