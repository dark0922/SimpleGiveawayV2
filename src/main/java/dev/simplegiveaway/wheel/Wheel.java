/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * The wheel itself: one or two vertical rings of heads with the center piece in the middle. It makes no
 * decisions - the winner is picked before it is built, and it only animates the landing.
 *
 * Every piece is an invisible, invulnerable, non-persistent marker armor stand tagged with
 * WHEEL_TAG (armor stands show reliably for Bedrock players). Non-persistent means nothing is ever saved
 * to the world, so a crash can't leave a wheel behind.
 */
public final class Wheel {
    private final SimpleGiveawayPlugin plugin;
    private final World world;
    private final Location center;
    private final Vector right;
    private final float yaw;
    private final List<WheelLayout.Ring> rings;
    private final int[] ringStart;      // first slot index of each ring
    private final double[] headScale;   // per ring
    private final double[] headOffset;  // per ring
    private final int totalSlots;
    private final int winnerSlot;
    private final int winnerRing;
    private final double[] finalTheta;
    private final CenterPiece piece;
    private final BeamPainter painter;
    private final boolean performance;

    private final List<ArmorStand> stands = new ArrayList<>();
    private final List<ArmorStand> extras = new ArrayList<>();
    private ArmorStand centerStand;
    private BukkitRunnable task;
    private double appliedCenterScale = 1;

    private int beamSlot = -1;
    private int beamAge;
    private boolean locked;
    private final double[] theta;

    public Wheel(SimpleGiveawayPlugin plugin, Location origin, List<WheelLayout.Ring> rings, int winnerSlot,
                 CenterPiece piece, BeamPainter painter) {
        this.plugin = plugin;
        FileConfiguration cfg = plugin.configs().config();
        this.world = origin.getWorld();
        this.rings = rings;
        this.piece = piece;
        this.painter = painter;
        this.performance = cfg.getBoolean("effects.performance-mode", false);
        this.ringStart = new int[rings.size()];
        this.headScale = new double[rings.size()];
        this.headOffset = new double[rings.size()];
        this.finalTheta = new double[rings.size()];
        this.theta = new double[rings.size()];
        int sum = 0;
        double fill = cfg.getDouble("wheel.head-size", 0.55);
        for (int r = 0; r < rings.size(); r++) {
            ringStart[r] = sum;
            WheelLayout.Ring ring = rings.get(r);
            sum += ring.slots();
            double spacing = 2 * Math.PI * ring.radius() / Math.max(1, ring.slots());
            headScale[r] = Math.max(0.5, Math.min(3.0, spacing * fill / 0.625));
            headOffset[r] = cfg.getDouble("wheel.head-offset", 1.72) * headScale[r];
        }
        this.totalSlots = sum;
        this.winnerSlot = winnerSlot;
        this.winnerRing = ringOf(winnerSlot);

        double outer = rings.get(0).radius();
        double baseRadius = cfg.getDouble("wheel.layout.base-radius", 7.0);
        double distance = cfg.getDouble("wheel.distance", 12.0) + Math.max(0, outer - baseRadius);
        Vector dir = origin.getDirection().setY(0);
        if (dir.lengthSquared() < 1.0E-6) {
            dir = new Vector(0, 0, 1);
        }
        dir.normalize();
        this.center = origin.clone().add(dir.clone().multiply(distance));
        this.center.setY(origin.getY() + outer + 0.6 + cfg.getDouble("wheel.height", 1.0));
        this.right = new Vector(-dir.getZ(), 0, dir.getX());
        Location facing = center.clone();
        facing.setDirection(dir.clone().multiply(-1));
        this.yaw = facing.getYaw();
    }

    public Location center() {
        return center.clone();
    }

    public double outerRadius() {
        return rings.get(0).radius();
    }

    private int ringOf(int slot) {
        for (int r = rings.size() - 1; r >= 0; r--) {
            if (slot >= ringStart[r]) {
                return r;
            }
        }
        return 0;
    }

    /** Slot 0 of each ring starts at the top; positive angles turn clockwise as seen from the host. */
    private Location headCenter(int slot) {
        int r = ringOf(slot);
        WheelLayout.Ring ring = rings.get(r);
        int i = slot - ringStart[r];
        double angle = 2 * Math.PI * i / ring.slots() + ring.direction() * theta[r];
        Vector offset = right.clone().multiply(ring.radius() * Math.sin(angle)).add(new Vector(0, ring.radius() * Math.cos(angle), 0));
        Location loc = center.clone().add(offset);
        loc.setYaw(yaw);
        loc.setPitch(0f);
        return loc;
    }

    private Location standSpot(int slot) {
        Location loc = headCenter(slot);
        loc.setY(loc.getY() - headOffset[ringOf(slot)]);
        return loc;
    }

    private ArmorStand spawnStand(Location loc, ItemStack helmet, double scale) {
        return world.spawn(loc, ArmorStand.class, stand -> {
            AttributeInstance sc = stand.getAttribute(Attribute.SCALE);
            if (sc != null) {
                sc.setBaseValue(scale);
            }
            stand.setInvisible(true);
            stand.setGravity(false);
            stand.setMarker(true);
            stand.setInvulnerable(true);
            stand.setSilent(true);
            stand.setPersistent(false);
            stand.setBasePlate(false);
            stand.setArms(false);
            stand.setCanPickupItems(false);
            stand.addScoreboardTag(SimpleGiveawayPlugin.WHEEL_TAG);
            if (helmet != null && stand.getEquipment() != null) {
                stand.getEquipment().setHelmet(helmet);
            }
        });
    }

    public void spawn(List<ItemStack> heads, ItemStack centerItem) {
        for (int s = 0; s < totalSlots; s++) {
            stands.add(spawnStand(standSpot(s), heads.get(s), headScale[ringOf(s)]));
        }
        FileConfiguration cfg = plugin.configs().config();
        String pointerName = cfg.getString("wheel.pointer", "GOLD_BLOCK");
        Material pointer = pointerName == null || pointerName.isBlank() ? null : Material.matchMaterial(pointerName);
        if (pointer != null && pointer.isItem() && rings.size() == 1) {
            double s = headScale[0];
            Location loc = center.clone().add(0, rings.get(0).radius() + 0.35 + 0.6 * s, 0);
            loc.setY(loc.getY() - headOffset[0]);
            loc.setYaw(yaw);
            extras.add(spawnStand(loc, new ItemStack(pointer), s));
        }
        if (piece != null && centerItem != null) {
            double base = cfg.getDouble("wheel.layout.base-radius", 7.0);
            double size = base * cfg.getDouble("wheel.center-size", 0.45) * piece.scale();
            // a skull is 0.5 blocks wide on a stand, a block 0.625: scale heads up so both look the same size
            double width = piece.isMob() ? 0.5 : 0.625;
            double scale = Math.max(0.3, Math.min(8.0, size / width));
            appliedCenterScale = scale;
            Location loc = center.clone();
            loc.setY(loc.getY() - 1.72 * scale);
            loc.setYaw(yaw);
            centerStand = spawnStand(loc, centerItem, scale);
        }
    }

    public String describe() {
        StringBuilder sb = new StringBuilder();
        sb.append(totalSlots).append(" heads, ").append(rings.size()).append(rings.size() == 1 ? " ring" : " rings").append(" (radius");
        for (WheelLayout.Ring r : rings) {
            sb.append(' ').append(String.format("%.1f", r.radius()));
        }
        sb.append("), center ").append(piece == null ? "none" : piece.key())
                .append(", beam ").append(painter == null ? "none" : painter.name());
        return sb.toString();
    }

    /**
     * Spins for totalTicks, easing out so the winning head stops at the top of its ring. The beam hops
     * between random heads, then locks onto the winner near the end.
     */
    public void spin(int totalTicks, Supplier<Collection<Player>> audience, Runnable onLanded) {
        FileConfiguration cfg = plugin.configs().config();
        double twoPi = 2 * Math.PI;
        int turns = Math.max(2, cfg.getInt("wheel.turns", 4));
        for (int r = 0; r < rings.size(); r++) {
            finalTheta[r] = twoPi * turns;
        }
        // land the winner on top of its ring
        WheelLayout.Ring wr = rings.get(winnerRing);
        int wi = winnerSlot - ringStart[winnerRing];
        double slotAngle = twoPi * wi / wr.slots();
        double landing = wr.direction() > 0 ? ((-slotAngle) % twoPi + twoPi) % twoPi : (slotAngle % twoPi + twoPi) % twoPi;
        finalTheta[winnerRing] = twoPi * turns + landing;

        double lockAt = Math.max(0.3, Math.min(0.95, cfg.getDouble("effects.beam-lock-progress", 0.8)));
        boolean beams = painter != null && centerStand != null;
        boolean spinSounds = true;
        int ambienceEvery = plugin.sounds().interval("spin-ambience", 30);
        double segment = twoPi / Math.max(1, rings.get(0).slots());

        task = new BukkitRunnable() {
            int ticks = 0;
            int lastSegment = 0;
            int nextHop = 10;

            @Override
            public void run() {
                ticks++;
                double progress = Math.min(1.0, ticks / (double) totalTicks);
                double eased = 1 - Math.pow(1 - progress, 3);
                for (int r = 0; r < rings.size(); r++) {
                    theta[r] = finalTheta[r] * eased;
                }
                for (int s = 0; s < stands.size(); s++) {
                    ArmorStand stand = stands.get(s);
                    if (stand.isValid()) {
                        stand.teleport(standSpot(s));
                    }
                }
                if (centerStand != null && centerStand.isValid()) {
                    centerStand.setRotation(yaw + ticks * 6f, 0f);
                }

                if (beams) {
                    if (!locked && progress >= lockAt) {
                        lockOn(audience);
                    } else if (!locked && ticks >= nextHop) {
                        ThreadLocalRandom random = ThreadLocalRandom.current();
                        int slot;
                        do {
                            slot = random.nextInt(totalSlots);
                        } while (slot == beamSlot && totalSlots > 1);
                        beamSlot = slot;
                        beamAge = 0;
                        playPieceSound(audience, piece.hopSound(), 0.35f, 1.1f);
                        nextHop = ticks + 8 + (int) (progress * 24) + random.nextInt(0, 5);
                    }
                    drawBeam();
                }

                // ticks as heads pass the top (they slow down with the wheel), plus the ominous ambience
                int seg = (int) Math.floor(theta[0] / segment);
                if (seg != lastSegment && spinSounds) {
                    lastSegment = seg;
                    float base = plugin.sounds().basePitch("spin-tick");
                    plugin.sounds().playAll(audience.get(), "spin-tick", base * (0.7f + 0.8f * (float) progress));
                }
                if (spinSounds && (ticks - 1) % ambienceEvery == 0) {
                    plugin.sounds().playAll(audience.get(), "spin-ambience");
                }

                if (ticks >= totalTicks) {
                    cancel();
                    task = null;
                    onLanded.run();
                }
            }
        };
        task.runTaskTimer(plugin, 1L, 1L);
    }

    private void lockOn(Supplier<Collection<Player>> audience) {
        locked = true;
        beamSlot = winnerSlot;
        beamAge = 0;
        playPieceSound(audience, piece == null ? "" : piece.lockSound(), 1f, 0.9f);
    }

    private void playPieceSound(Supplier<Collection<Player>> audience, String sound, float volume, float pitch) {
        if (sound == null || sound.isBlank() || !plugin.configs().sounds().getBoolean("enabled", true)) {
            return;
        }
        for (Player p : audience.get()) {
            p.playSound(p.getLocation(), sound, SoundCategory.MASTER, volume, pitch);
        }
    }

    private void drawBeam() {
        if (beamSlot < 0 || painter == null) {
            return;
        }
        painter.draw(center.clone(), headCenter(beamSlot), beamAge);
        beamAge++;
    }

    /** After landing: keep the beam on the winner for a moment, then an impact burst, then the callback. */
    public void hold(int ticks, Supplier<Collection<Player>> audience, Runnable after) {
        if (painter == null || centerStand == null || ticks <= 0) {
            beamSlot = -1;
            after.run();
            return;
        }
        if (!locked) {
            lockOn(audience);
        }
        beamSlot = winnerSlot;
        task = new BukkitRunnable() {
            int left = ticks;

            @Override
            public void run() {
                if (left-- <= 0) {
                    cancel();
                    task = null;
                    Location head = headCenter(winnerSlot);
                    world.spawnParticle(Particle.FIREWORK, head, performance ? 15 : 35, 0.45, 0.45, 0.45, 0.05, null, true);
                    beamSlot = -1;
                    after.run();
                    return;
                }
                drawBeam();
            }
        };
        task.runTaskTimer(plugin, 1L, 1L);
    }

    public void despawn() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        beamSlot = -1;
        for (ArmorStand stand : stands) {
            if (stand.isValid()) {
                stand.remove();
            }
        }
        for (ArmorStand stand : extras) {
            if (stand.isValid()) {
                stand.remove();
            }
        }
        if (centerStand != null && centerStand.isValid()) {
            centerStand.remove();
        }
        stands.clear();
        extras.clear();
        centerStand = null;
    }

    public double centerScale() {
        return appliedCenterScale;
    }
}
