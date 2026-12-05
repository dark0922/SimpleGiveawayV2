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

import java.util.concurrent.ThreadLocalRandom;

/** Draws any BeamStyles.Style (the 100+ library beams, plus the Enderman / Villager / Elder Guardian beams). */
public final class StylePainter implements BeamPainter {
    private final BeamStyles.Style st;
    private final String label;
    private final int density; // 1 = full, 2 = every other point (performance mode)

    public StylePainter(BeamStyles.Style style, String label, boolean performance) {
        this.st = style;
        this.label = label == null ? style.name() : label;
        this.density = performance ? 2 : 1;
    }

    @Override
    public String name() {
        return label;
    }

    @Override
    public void draw(Location from, Location to, int age) {
        World world = from.getWorld();
        if (world == null) {
            return;
        }
        Vector line = to.toVector().subtract(from.toVector());
        double length = line.length();
        if (length < 0.5) {
            return;
        }
        Vector dir = line.clone().normalize();
        Vector ref = Math.abs(dir.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector u = dir.clone().crossProduct(ref).normalize();
        Vector v = dir.clone().crossProduct(u).normalize();

        double stepLen = (st.mode() == BeamStyles.Mode.JAGGED ? 0.5 : (st.mode() == BeamStyles.Mode.FAN ? 0.45 : 0.3)) * density;
        int count = (int) (length / stepLen) - 1;
        Location base = from.clone().add(dir.clone().multiply(1.2));
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double charge = Math.min(1.0, age / 30.0);

        for (int i = 0; i < count; i++) {
            double along = i * stepLen;
            double frac = count <= 1 ? 0 : i / (double) (count - 1);
            Location point = base.clone().add(dir.clone().multiply(along));
            switch (st.mode()) {
                case FADE -> emit(world, Particle.DUST, point, 1, 0, 1.5f, lerp(st.a(), st.b(), frac));
                case CHARGE -> emit(world, Particle.DUST, point, 1, 0, 1.5f, lerp(st.a(), st.b(), charge));
                case PULSE -> {
                    long band = (long) Math.floor((along - age * 0.45) / 1.2);
                    emit(world, Particle.DUST, point, 1, 0, 1.6f, (band & 1L) == 0 ? st.a() : st.b());
                }
                case RAINBOW -> emit(world, Particle.DUST, point, 1, 0, 1.5f, hsv(wrap(i * 0.035 + age * 0.04)));
                case HELIX, RAINBOW_HELIX -> {
                    double angle = i * 0.45 + age * 0.35;
                    double r = 0.45;
                    Vector off1 = u.clone().multiply(Math.cos(angle) * r).add(v.clone().multiply(Math.sin(angle) * r));
                    Color c1 = st.mode() == BeamStyles.Mode.HELIX ? st.a() : hsv(wrap(i * 0.035 + age * 0.04));
                    Color c2 = st.mode() == BeamStyles.Mode.HELIX ? st.b() : hsv(wrap(i * 0.035 + age * 0.04 + 0.5));
                    if (st.solo() != null) {
                        emit(world, st.solo(), point.clone().add(off1), 1, 0, 1.3f, c1);
                        emit(world, st.solo(), point.clone().subtract(off1), 1, 0, 1.3f, c2);
                    } else {
                        emit(world, Particle.DUST, point.clone().add(off1), 1, 0, 1.3f, c1);
                        emit(world, Particle.DUST, point.clone().subtract(off1), 1, 0, 1.3f, c2);
                        if ((i & 1) == 0) {
                            emit(world, Particle.DUST, point, 1, 0, 0.9f, lerp(c1, c2, 0.5));
                        }
                    }
                }
                case SOLO -> emit(world, st.solo(), point, st.soloThickness(), st.soloThickness() > 1 ? 0.1 : 0, 1.5f, Color.WHITE);
                case FAN -> {
                    double w = 0.2 + 0.5 * (0.5 + 0.5 * Math.sin(along * 0.5 - age * 0.35));
                    for (int k = -2; k <= 2; k++) {
                        Location spot = point.clone().add(u.clone().multiply(k * w / 2.0));
                        if (st.solo() != null) {
                            emit(world, st.solo(), spot, st.soloThickness(),
                                    st.soloThickness() > 1 ? 0.05 * st.soloThickness() : 0, 1.3f, Color.WHITE);
                        } else {
                            emit(world, Particle.DUST, spot, 1, 0, 1.3f, lerp(st.a(), st.b(), frac));
                        }
                    }
                }
                case WAVE -> {
                    double phase = along * 1.1 - age * 0.5;
                    Vector off = u.clone().multiply(Math.sin(phase) * 0.45).add(v.clone().multiply(Math.cos(phase) * 0.15));
                    if (st.solo() != null) {
                        emit(world, st.solo(), point.clone().add(off), 1, 0, 1.4f, Color.WHITE);
                        emit(world, st.solo(), point.clone().subtract(off), 1, 0, 1.4f, Color.WHITE);
                    } else {
                        emit(world, Particle.DUST, point.clone().add(off), 1, 0, 1.4f, lerp(st.a(), st.b(), frac));
                        emit(world, Particle.DUST, point.clone().subtract(off), 1, 0, 1.4f, lerp(st.b(), st.a(), frac));
                    }
                }
                case TORNADO -> {
                    double r = 0.1 + 0.75 * frac;
                    for (int strand = 0; strand < 3; strand++) {
                        double angle = i * 0.5 + age * 0.3 + strand * 2.0944;
                        Vector off = u.clone().multiply(Math.cos(angle) * r).add(v.clone().multiply(Math.sin(angle) * r));
                        if (st.solo() != null) {
                            emit(world, st.solo(), point.clone().add(off), 1, 0, 1.3f, Color.WHITE);
                        } else {
                            Color c = strand == 0 ? st.a() : strand == 1 ? st.b() : lerp(st.a(), st.b(), 0.5);
                            emit(world, Particle.DUST, point.clone().add(off), 1, 0, 1.3f, c);
                        }
                    }
                }
                case JAGGED -> {
                    Location jag = point.clone().add(random.nextDouble(-0.3, 0.3), random.nextDouble(-0.3, 0.3),
                            random.nextDouble(-0.3, 0.3));
                    emit(world, st.solo(), jag, st.soloThickness(), 0.05, 1.3f, Color.WHITE);
                }
            }
            if (st.accent() != null && random.nextDouble() < st.accentChance()) {
                emit(world, st.accent(), point.clone().add(random.nextDouble(-0.3, 0.3), random.nextDouble(-0.3, 0.3),
                        random.nextDouble(-0.3, 0.3)), 1, 0, 1.5f, Color.WHITE);
            }
        }
    }

    static void emit(World world, Particle particle, Location loc, int count, double spread, float dustSize, Color color) {
        if (particle == null) {
            return;
        }
        Object data = particle == Particle.DUST ? new Particle.DustOptions(color, dustSize) : null;
        world.spawnParticle(particle, loc, count, spread, spread, spread, 0, data, true);
    }

    static double wrap(double hue) {
        return ((hue % 1.0) + 1.0) % 1.0;
    }

    static Color lerp(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return Color.fromRGB(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    static Color hsv(double hue) {
        double h = hue * 6.0;
        int sector = (int) Math.floor(h) % 6;
        double f = h - Math.floor(h);
        int up = (int) Math.round(255 * f);
        int down = 255 - up;
        return switch (sector) {
            case 0 -> Color.fromRGB(255, up, 0);
            case 1 -> Color.fromRGB(down, 255, 0);
            case 2 -> Color.fromRGB(0, 255, up);
            case 3 -> Color.fromRGB(0, down, 255);
            case 4 -> Color.fromRGB(up, 0, 255);
            default -> Color.fromRGB(255, 0, down);
        };
    }
}
