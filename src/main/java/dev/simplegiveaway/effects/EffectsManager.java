/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.effects;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The firework show around the wheel. Fireworks are tagged so they never hurt anyone.
 * (Win / lose sounds, particles and effects are run by the WinSequenceManager.)
 */
public final class EffectsManager {
    private final SimpleGiveawayPlugin plugin;
    private final NamespacedKey fireworkKey;

    public EffectsManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
        this.fireworkKey = new NamespacedKey(plugin, "firework");
    }

    public NamespacedKey fireworkKey() {
        return fireworkKey;
    }

    static Particle particle(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            Particle p = Particle.valueOf(name.trim().toUpperCase(Locale.ROOT));
            return p.getDataType() == Void.class ? p : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ fireworks

    private record Look(FireworkEffect.Type type, Color[] colors, Color[] fade, boolean trail, boolean flicker) {
        FireworkEffect effect() {
            return FireworkEffect.builder().with(type).withColor(colors).withFade(fade).trail(trail).flicker(flicker).build();
        }
    }

    private static final Color PINK = Color.fromRGB(255, 105, 180);
    private static final Color GOLD = Color.fromRGB(255, 200, 40);
    private static final Color TEAL = Color.fromRGB(0, 200, 190);
    private static final Color SKY = Color.fromRGB(90, 170, 255);
    private static final Color LIME = Color.fromRGB(150, 255, 80);

    private static final List<Look[]> SHOWS = List.of(
            new Look[]{new Look(FireworkEffect.Type.BURST, new Color[]{GOLD, Color.ORANGE}, new Color[]{Color.WHITE}, true, true)},
            new Look[]{new Look(FireworkEffect.Type.STAR, new Color[]{Color.RED, Color.ORANGE}, new Color[]{Color.YELLOW}, false, true)},
            new Look[]{new Look(FireworkEffect.Type.BALL, new Color[]{Color.GREEN, LIME}, new Color[]{Color.WHITE}, false, false)},
            new Look[]{new Look(FireworkEffect.Type.STAR, new Color[]{TEAL, Color.AQUA}, new Color[]{SKY}, true, false)},
            new Look[]{new Look(FireworkEffect.Type.BURST, new Color[]{Color.PURPLE, Color.FUCHSIA}, new Color[]{Color.WHITE}, true, false)},
            new Look[]{new Look(FireworkEffect.Type.BALL, new Color[]{Color.WHITE, Color.SILVER}, new Color[]{Color.GRAY}, false, true)},
            new Look[]{new Look(FireworkEffect.Type.STAR, new Color[]{PINK, Color.FUCHSIA}, new Color[]{Color.WHITE}, true, true)},
            new Look[]{new Look(FireworkEffect.Type.BURST, new Color[]{GOLD}, new Color[]{Color.ORANGE}, true, false),
                    new Look(FireworkEffect.Type.STAR, new Color[]{Color.WHITE}, new Color[]{Color.YELLOW}, false, true)},
            new Look[]{new Look(FireworkEffect.Type.BALL, new Color[]{Color.AQUA}, new Color[]{Color.BLUE}, true, false),
                    new Look(FireworkEffect.Type.BURST, new Color[]{Color.WHITE}, new Color[]{SKY}, false, true)});

    /** A staggered show around the wheel at different heights, plus a gold finale. Visible to everyone. */
    public void fireworks(Location where, double radius) {
        if (!plugin.toggles().on(ToggleManager.Feature.FIREWORKS)) {
            return;
        }
        World world = where.getWorld();
        if (world == null) {
            return;
        }
        int count = Math.max(1, plugin.configs().config().getInt("effects.firework-count", 12));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            long delay = 2L + i * 5L + random.nextInt(4);
            int power = new int[]{1, 1, 2, 2, 2, 3}[random.nextInt(6)];
            double angle = random.nextDouble(0, Math.PI * 2);
            double dist = radius + random.nextDouble(2, 9);
            Look[] look = SHOWS.get(random.nextInt(SHOWS.size()));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                double x = where.getX() + Math.cos(angle) * dist;
                double z = where.getZ() + Math.sin(angle) * dist;
                double y = Math.min(world.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z)) + 1, where.getY() - 2);
                launch(new Location(world, x, y, z), power, look);
            }, delay);
        }
        long finale = 2L + count * 5L + 12L;
        for (int k = 0; k < 3; k++) {
            final int n = k;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                double a = n * (Math.PI * 2 / 3);
                Location at = new Location(world, where.getX() + Math.cos(a) * (radius + 3), where.getY() - 2,
                        where.getZ() + Math.sin(a) * (radius + 3));
                launch(at, 1, new Look[]{new Look(FireworkEffect.Type.BURST, new Color[]{GOLD, Color.ORANGE},
                        new Color[]{Color.WHITE}, true, true)});
            }, finale + n * 3L);
        }
    }

    private void launch(Location at, int power, Look[] look) {
        World world = at.getWorld();
        if (world == null) {
            return;
        }
        Firework firework = world.spawn(at, Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        for (Look l : look) {
            meta.addEffect(l.effect());
        }
        meta.setPower(power);
        firework.setFireworkMeta(meta);
        firework.getPersistentDataContainer().set(fireworkKey, PersistentDataType.BYTE, (byte) 1);
    }
}
