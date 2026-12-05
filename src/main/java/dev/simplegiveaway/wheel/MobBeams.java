/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The hard-locked beams for mob heads. When a mob head is the center piece, only its own beam is used,
 * in a random style each spin. Everything here is particles only: no real fireballs, lightning or mobs.
 */
public final class MobBeams {
    private MobBeams() {
    }

    public static List<String> styles(MobType mob) {
        return switch (mob) {
            case WARDEN -> List.of("straight", "spiral", "fan", "pulse");
            case BLAZE -> List.of("single", "triple", "rapid", "spiral", "arc");
            default -> new ArrayList<>(particleStyles(mob).keySet());
        };
    }

    /** Picks a random style for this mob (or the named one, if it exists). */
    public static BeamPainter painter(MobType mob, String styleName, boolean performance) {
        List<String> names = styles(mob);
        String style = styleName != null && names.contains(styleName) ? styleName
                : names.get(ThreadLocalRandom.current().nextInt(names.size()));
        String label = mob.name().toLowerCase() + "_" + style;
        return switch (mob) {
            case WARDEN -> new WardenPainter(style, label, performance);
            case BLAZE -> new BlazePainter(style, label, performance);
            default -> new StylePainter(particleStyles(mob).get(style), label, performance);
        };
    }

    private static Color hex(String h) {
        return Color.fromRGB(Integer.parseInt(h.substring(1), 16));
    }

    /** Enderman, Villager and Elder Guardian: their own particle in different shapes. */
    private static Map<String, BeamStyles.Style> particleStyles(MobType mob) {
        Map<String, BeamStyles.Style> m = new LinkedHashMap<>();
        BeamStyles.Mode solo = BeamStyles.Mode.SOLO;
        BeamStyles.Mode fan = BeamStyles.Mode.FAN;
        switch (mob) {
            case ENDERMAN -> {
                Color a = hex("#8A2BE2");
                Color b = hex("#E0B0FF");
                m.put("beam", new BeamStyles.Style("enderman_beam", solo, a, b, null, 0, Particle.PORTAL, 4));
                m.put("fan", new BeamStyles.Style("enderman_fan", fan, a, b, null, 0, Particle.PORTAL, 5));
                m.put("blade", new BeamStyles.Style("enderman_blade", fan, a, b, Particle.REVERSE_PORTAL, 0.2, Particle.PORTAL, 3));
                m.put("spiral", new BeamStyles.Style("enderman_spiral", BeamStyles.Mode.HELIX, a, b, null, 0, Particle.PORTAL, 1));
                m.put("tornado", new BeamStyles.Style("enderman_tornado", BeamStyles.Mode.TORNADO, a, b, null, 0, Particle.PORTAL, 1));
                m.put("wave", new BeamStyles.Style("enderman_wave", BeamStyles.Mode.WAVE, a, b, null, 0, Particle.REVERSE_PORTAL, 1));
            }
            case VILLAGER -> {
                Color a = hex("#3BD16F");
                Color b = hex("#B9FFD9");
                m.put("beam", new BeamStyles.Style("villager_beam", solo, a, b, null, 0, Particle.HAPPY_VILLAGER, 2));
                m.put("fan", new BeamStyles.Style("villager_fan", fan, a, b, null, 0, Particle.HAPPY_VILLAGER, 2));
                m.put("blade", new BeamStyles.Style("villager_blade", fan, a, b, null, 0, Particle.HAPPY_VILLAGER, 1));
                m.put("spiral", new BeamStyles.Style("villager_spiral", BeamStyles.Mode.HELIX, a, b, null, 0, Particle.HAPPY_VILLAGER, 1));
                m.put("tornado", new BeamStyles.Style("villager_tornado", BeamStyles.Mode.TORNADO, a, b, null, 0, Particle.HAPPY_VILLAGER, 1));
                m.put("wave", new BeamStyles.Style("villager_wave", BeamStyles.Mode.WAVE, a, b, null, 0, Particle.HAPPY_VILLAGER, 1));
            }
            default -> { // ELDER_GUARDIAN: teal and purple, with bubbles
                Color a = hex("#5CE6E6");
                Color b = hex("#7B3FE4");
                Particle bubble = Particle.BUBBLE_POP;
                m.put("beam", new BeamStyles.Style("elder_guardian_beam", BeamStyles.Mode.CHARGE, a, b, bubble, 0.2, null, 0));
                m.put("fan", new BeamStyles.Style("elder_guardian_fan", fan, a, b, bubble, 0.15, null, 0));
                m.put("blade", new BeamStyles.Style("elder_guardian_blade", BeamStyles.Mode.PULSE, a, b, bubble, 0.15, null, 0));
                m.put("spiral", new BeamStyles.Style("elder_guardian_spiral", BeamStyles.Mode.HELIX, a, b, bubble, 0.15, null, 0));
                m.put("tornado", new BeamStyles.Style("elder_guardian_tornado", BeamStyles.Mode.TORNADO, a, b, bubble, 0.12, null, 0));
                m.put("wave", new BeamStyles.Style("elder_guardian_wave", BeamStyles.Mode.WAVE, a, b, bubble, 0.12, null, 0));
            }
        }
        return m;
    }

    /** Shared geometry for the custom painters. */
    private abstract static class Geometry implements BeamPainter {
        final String style;
        final String label;
        final boolean performance;

        Geometry(String style, String label, boolean performance) {
            this.style = style;
            this.label = label;
            this.performance = performance;
        }

        @Override
        public String name() {
            return label;
        }

        static Vector[] basis(Vector dir) {
            Vector ref = Math.abs(dir.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
            Vector u = dir.clone().crossProduct(ref).normalize();
            Vector v = dir.clone().crossProduct(u).normalize();
            return new Vector[]{u, v};
        }
    }

    /** Warden: sonic boom rings with dark sculk particles. */
    private static final class WardenPainter extends Geometry {
        WardenPainter(String style, String label, boolean performance) {
            super(style, label, performance);
        }

        @Override
        public void draw(Location from, Location to, int age) {
            World w = from.getWorld();
            if (w == null) {
                return;
            }
            Vector line = to.toVector().subtract(from.toVector());
            double length = line.length();
            if (length < 1) {
                return;
            }
            Vector dir = line.clone().normalize();
            Vector[] b = basis(dir);
            Location start = from.clone().add(dir.clone().multiply(1.2));
            double usable = length - 1.2;
            boolean frame = age % (performance ? 4 : 2) == 0; // sonic booms are big; not every tick
            ThreadLocalRandom r = ThreadLocalRandom.current();

            switch (style) {
                case "spiral" -> {
                    if (!frame) {
                        break;
                    }
                    for (double d = 0; d < usable; d += 1.1) {
                        double angle = d * 0.9 + age * 0.25;
                        Vector off = b[0].clone().multiply(Math.cos(angle) * 0.6).add(b[1].clone().multiply(Math.sin(angle) * 0.6));
                        w.spawnParticle(Particle.SONIC_BOOM, start.clone().add(dir.clone().multiply(d)).add(off), 1, 0, 0, 0, 0, null, true);
                    }
                }
                case "fan" -> {
                    if (!frame) {
                        break;
                    }
                    for (int k = -2; k <= 2; k++) {
                        for (double d = 0; d < usable; d += 1.4) {
                            double spread = (d / usable) * 0.55 * k;
                            Location p = start.clone().add(dir.clone().multiply(d)).add(b[0].clone().multiply(spread));
                            w.spawnParticle(Particle.SONIC_BOOM, p, 1, 0, 0, 0, 0, null, true);
                        }
                    }
                }
                case "pulse" -> {
                    // a dark thread with a sonic wave travelling along it
                    for (double d = 0; d < usable; d += performance ? 0.6 : 0.35) {
                        StylePainter.emit(w, Particle.DUST, start.clone().add(dir.clone().multiply(d)), 1, 0, 1.0f, Color.fromRGB(0x0A3A3A));
                    }
                    double head = (age * 0.9) % Math.max(1, usable);
                    for (int k = 0; k < 3; k++) {
                        double d = head - k * 0.8;
                        if (d >= 0) {
                            w.spawnParticle(Particle.SONIC_BOOM, start.clone().add(dir.clone().multiply(d)), 1, 0, 0, 0, 0, null, true);
                        }
                    }
                }
                default -> { // straight
                    if (!frame) {
                        break;
                    }
                    for (double d = 0; d < usable; d += 1.0) {
                        w.spawnParticle(Particle.SONIC_BOOM, start.clone().add(dir.clone().multiply(d)), 1, 0, 0, 0, 0, null, true);
                    }
                }
            }
            // sculk souls drift along every style
            int souls = performance ? 1 : 3;
            for (int i = 0; i < souls; i++) {
                Location p = start.clone().add(dir.clone().multiply(r.nextDouble(0, Math.max(0.1, usable))));
                w.spawnParticle(Particle.SCULK_SOUL, p, 1, 0.2, 0.2, 0.2, 0.01, null, true);
            }
        }
    }

    /** Blaze: fire charges shot at the heads, with flame and smoke trails. Visual only. */
    private static final class BlazePainter extends Geometry {
        BlazePainter(String style, String label, boolean performance) {
            super(style, label, performance);
        }

        @Override
        public void draw(Location from, Location to, int age) {
            World w = from.getWorld();
            if (w == null) {
                return;
            }
            Vector line = to.toVector().subtract(from.toVector());
            double length = line.length();
            if (length < 1) {
                return;
            }
            Vector dir = line.clone().normalize();
            Vector[] b = basis(dir);
            Location start = from.clone().add(dir.clone().multiply(1.2));
            double usable = Math.max(1, length - 1.2);
            double speed = 0.9;

            switch (style) {
                case "triple" -> { // three quick shots, then a pause, like a real blaze
                    double cycle = usable + 6;
                    double lead = (age * speed) % cycle;
                    for (int k = 0; k < 3; k++) {
                        double d = lead - k * 1.4;
                        if (d >= 0 && d <= usable) {
                            ball(w, start, dir, d, null);
                        }
                    }
                }
                case "rapid" -> {
                    for (double k = 0; k < usable; k += 1.6) {
                        ball(w, start, dir, (age * speed + k) % usable, null);
                    }
                }
                case "spiral" -> {
                    for (double k = 0; k < usable; k += 1.8) {
                        double d = (age * speed + k) % usable;
                        double angle = d * 0.8 + age * 0.3;
                        Vector off = b[0].clone().multiply(Math.cos(angle) * 0.5).add(b[1].clone().multiply(Math.sin(angle) * 0.5));
                        ball(w, start, dir, d, off);
                    }
                }
                case "arc" -> {
                    double d = (age * speed) % usable;
                    double t = d / usable;
                    Vector lift = new Vector(0, Math.sin(Math.PI * t) * usable * 0.18, 0);
                    ball(w, start, dir, d, lift);
                }
                default -> ball(w, start, dir, (age * speed) % usable, null); // single
            }
        }

        private void ball(World w, Location start, Vector dir, double d, Vector offset) {
            Location p = start.clone().add(dir.clone().multiply(d));
            if (offset != null) {
                p.add(offset);
            }
            w.spawnParticle(Particle.FLAME, p, performance ? 4 : 8, 0.12, 0.12, 0.12, 0.005, null, true);
            Location tail = p.clone().subtract(dir.clone().multiply(0.5));
            w.spawnParticle(Particle.LARGE_SMOKE, tail, 1, 0.05, 0.05, 0.05, 0.0, null, true);
            if (!performance) {
                w.spawnParticle(Particle.SMOKE, tail.clone().subtract(dir.clone().multiply(0.4)), 2, 0.05, 0.05, 0.05, 0.0, null, true);
            }
        }
    }
}
