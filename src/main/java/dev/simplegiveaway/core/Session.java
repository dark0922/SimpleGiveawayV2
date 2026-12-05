/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.core;

import dev.simplegiveaway.players.Entrant;
import org.bukkit.Location;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** All data for one giveaway. Created by /gstart (or /giveaway test) and thrown away when it ends. */
public final class Session {
    private final UUID hostId;
    private final String hostName;
    private final String prize;
    private final boolean test;
    private final Location startSpot;
    private final long startedAt = System.currentTimeMillis();
    private final Map<UUID, Entrant> entries = new LinkedHashMap<>();
    private final Set<UUID> fakeIds = new HashSet<>();

    private Location origin;      // where the wheel spawns (in front of whoever closed it)
    private UUID closedBy;        // who ran /gclose (null for auto-close)
    private long autoCloseAt;     // epoch millis, 0 = none
    private int countdownLeft;
    private String forcedPiece;   // /giveaway test only
    private String forcedBeam;    // /giveaway test only

    public Session(UUID hostId, String hostName, String prize, boolean test, Location startSpot) {
        this.hostId = hostId;
        this.hostName = hostName;
        this.prize = prize == null ? "" : prize;
        this.test = test;
        this.startSpot = startSpot == null ? null : startSpot.clone();
    }

    public UUID hostId() { return hostId; }
    public String hostName() { return hostName; }
    public String prize() { return prize; }
    public boolean hasPrize() { return !prize.isBlank(); }
    public boolean test() { return test; }
    public Location startSpot() { return startSpot == null ? null : startSpot.clone(); }
    public long startedAt() { return startedAt; }

    public boolean isHost(UUID id) { return hostId != null && hostId.equals(id); }

    public Map<UUID, Entrant> entriesMap() { return entries; }
    public Collection<Entrant> entries() { return Collections.unmodifiableCollection(entries.values()); }
    public int count() { return entries.size(); }
    public boolean hasEntered(UUID id) { return entries.containsKey(id); }

    public Set<UUID> fakeIds() { return fakeIds; }
    public boolean isFake(UUID id) { return fakeIds.contains(id); }

    public Location origin() { return origin == null ? null : origin.clone(); }
    public void origin(Location loc) { this.origin = loc == null ? null : loc.clone(); }
    public UUID closedBy() { return closedBy; }
    public void closedBy(UUID id) { this.closedBy = id; }
    public long autoCloseAt() { return autoCloseAt; }
    public void autoCloseAt(long at) { this.autoCloseAt = at; }
    public int countdownLeft() { return countdownLeft; }
    public void countdownLeft(int left) { this.countdownLeft = left; }
    public String forcedPiece() { return forcedPiece; }
    public void forcedPiece(String key) { this.forcedPiece = key; }
    public String forcedBeam() { return forcedBeam; }
    public void forcedBeam(String key) { this.forcedBeam = key; }
}
