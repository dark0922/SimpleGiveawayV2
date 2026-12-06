/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.core;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.api.GiveawayEvents;
import dev.simplegiveaway.players.Entrant;
import dev.simplegiveaway.wheel.BeamPainter;
import dev.simplegiveaway.wheel.BeamStyles;
import dev.simplegiveaway.wheel.CenterPiece;
import dev.simplegiveaway.wheel.MobBeams;
import dev.simplegiveaway.wheel.MobType;
import dev.simplegiveaway.wheel.StylePainter;
import dev.simplegiveaway.wheel.Wheel;
import dev.simplegiveaway.wheel.WheelLayout;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.profile.PlayerProfile;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Runs a giveaway from start to finish:
 *   /gstart -> OPEN -> /gclose (or auto-close) -> COUNTDOWN 3-2-1 -> LOCKED -> SPINNING -> FINISHED -> IDLE
 * plus cancel and /giveaway test (the exact same sequence with fake entrants, seen only by the tester).
 */
public final class SequenceManager {
    private final SimpleGiveawayPlugin plugin;
    private Wheel currentWheel;
    // Hosts who were offline when their giveaway finished: told who won when they rejoin.
    private final Map<UUID, String> missedWinners = new HashMap<>();

    public SequenceManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration cfg() {
        return plugin.configs().config();
    }

    private SessionManager sessions() {
        return plugin.sessions();
    }

    private int minimum() {
        return Math.max(1, cfg().getInt("settings.minimum-entries", 2));
    }

    // ------------------------------------------------------------------ start

    public void start(Player host, String prize) {
        if (sessions().running()) {
            plugin.messages().send(host, sessions().session().test() ? "test-busy" : "already-running");
            return;
        }
        Session s = new Session(host.getUniqueId(), host.getName(), prize, false, host.getLocation());
        sessions().begin(s);
        plugin.entries().clearCooldowns();
        plugin.recovery().saveActive(s);
        plugin.recovery().clearStaffNotice();
        plugin.messages().broadcast(s.hasPrize() ? "start" : "start-noprize", "prize", s.prize(), "host", s.hostName());
        plugin.hud().start();
        scheduleAutoClose(s);
        plugin.hud().refresh();
        plugin.discord().post("started", "host", s.hostName(), "prize", s.hasPrize() ? s.prize() : "-");
        Bukkit.getPluginManager().callEvent(new GiveawayEvents.Start(s.hostName(), s.prize()));
    }

    private void scheduleAutoClose(Session s) {
        double minutes = cfg().getDouble("settings.auto-close-minutes", 2);
        if (minutes <= 0) {
            s.autoCloseAt(0);
            double cancelMinutes = cfg().getDouble("settings.auto-cancel-minutes", 120);
            if (cancelMinutes > 0) {
                plugin.timers().later(TimerManager.AUTO_CANCEL, Math.round(cancelMinutes * 1200), () -> {
                    if (sessions().phase() == Phase.OPEN && sessions().session() == s) {
                        plugin.messages().broadcast("cancelled-auto");
                        endSession("CANCELLED", "Ran too long");
                    }
                });
            }
            return;
        }
        long ticks = Math.round(minutes * 1200);
        s.autoCloseAt(System.currentTimeMillis() + ticks * 50L);
        plugin.timers().later(TimerManager.AUTO_CLOSE, ticks, () -> autoClose(s));
        long warnAt = ticks - 600; // 30 seconds before
        if (warnAt > 20) {
            plugin.timers().later(TimerManager.AUTO_CLOSE_WARNING, warnAt, () -> {
                Player host = sessions().hostPlayer();
                if (host != null && sessions().phase() == Phase.OPEN && sessions().session() == s) {
                    plugin.messages().send(host, "auto-close-warning");
                }
            });
        }
    }

    /** Nobody ran /gclose: close it automatically (also when the host is offline). */
    private void autoClose(Session s) {
        if (sessions().session() != s || sessions().phase() != Phase.OPEN) {
            return;
        }
        s.autoCloseAt(0);
        if (s.count() < minimum()) {
            plugin.messages().broadcast("cancelled-min", "count", String.valueOf(s.count()), "min", String.valueOf(minimum()));
            plugin.discord().post("cancelled", "reason", "not enough entries");
            endSession("CANCELLED", "Not enough entries");
            return;
        }
        if (plugin.locks().busy()) {
            plugin.timers().later(TimerManager.AUTO_CLOSE, 100L, () -> autoClose(s)); // a wheel is still clearing
            return;
        }
        beginCountdown(sessions().hostPlayer());
    }

    // ------------------------------------------------------------------ close

    public void close(CommandSender sender) {
        Session s = sessions().session();
        if (s == null || s.test()) {
            plugin.messages().send(sender, "no-giveaway");
            return;
        }
        if (!plugin.roles().canControl(sender)) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        if (sessions().phase() != Phase.OPEN) {
            plugin.messages().send(sender, "too-late");
            return;
        }
        if (plugin.locks().busy()) {
            plugin.messages().send(sender, "wheel-busy");
            return;
        }
        if (s.count() < minimum()) {
            plugin.messages().send(sender, "not-enough", "count", String.valueOf(s.count()), "min", String.valueOf(minimum()));
            return;
        }
        beginCountdown(sender instanceof Player p ? p : null);
    }

    /** 3-2-1 with entries still open, then lock. */
    private void beginCountdown(Player runner) {
        Session s = sessions().session();
        sessions().set(Phase.COUNTDOWN);
        plugin.timers().cancel(TimerManager.AUTO_CLOSE);
        plugin.timers().cancel(TimerManager.AUTO_CLOSE_WARNING);
        plugin.timers().cancel(TimerManager.AUTO_CANCEL);
        s.autoCloseAt(0);
        plugin.heads().prefetch(s.entries());
        Player host = sessions().hostPlayer();
        Location origin = runner != null ? runner.getLocation() : host != null ? host.getLocation() : s.startSpot();
        s.origin(origin);
        s.closedBy(runner == null ? null : runner.getUniqueId());

        if (s.test()) {
            plugin.messages().sendAll(audience(), "closing");
        } else {
            plugin.messages().broadcast("closing");
        }

        int seconds = Math.max(1, cfg().getInt("settings.countdown-seconds", 3));
        long interval = Math.max(5L, cfg().getLong("settings.countdown-interval-ticks", 20L));
        final int[] left = {seconds};
        Runnable tick = () -> {
            if (sessions().session() != s) {
                plugin.timers().cancel(TimerManager.COUNTDOWN);
                return;
            }
            if (left[0] > 0) {
                float base = plugin.sounds().basePitch("countdown-tick");
                plugin.sounds().playAll(audience(), "countdown-tick", base + (seconds - left[0]) * 0.25f);
                s.countdownLeft(left[0]);
                plugin.messages().sendAll(audience(), "countdown", "seconds", String.valueOf(left[0]));
                plugin.hud().refresh();
                left[0]--;
            } else {
                plugin.timers().cancel(TimerManager.COUNTDOWN);
                lock();
            }
        };
        tick.run(); // first number goes out in the same instant as the command
        plugin.timers().repeat(TimerManager.COUNTDOWN, interval, interval, tick);
    }

    private void lock() {
        Session s = sessions().session();
        if (s == null) {
            return;
        }
        if (!s.test() && s.count() < minimum()) {
            // people left during the countdown: back to open instead of failing
            plugin.messages().sendAll(audience(), "lock-failed", "count", String.valueOf(s.count()), "min", String.valueOf(minimum()));
            sessions().set(Phase.OPEN);
            scheduleAutoClose(s);
            plugin.hud().refresh();
            return;
        }
        sessions().set(Phase.LOCKED);
        plugin.hud().refresh();
        plugin.heads().prefetch(s.entries());
        plugin.sounds().playAll(audience(), "lock");
        plugin.messages().sendAll(audience(), "locked");
        if (!s.test()) {
            plugin.discord().post("closed", "count", String.valueOf(s.count()));
            Bukkit.getPluginManager().callEvent(new GiveawayEvents.Lock(s.count()));
        }
        long delay = Math.max(1L, cfg().getLong("settings.lock-delay-ticks", 30L));
        plugin.timers().later(TimerManager.LOCK_DELAY, delay, this::spin);
    }

    // ------------------------------------------------------------------ spin

    private void spin() {
        Session s = sessions().session();
        if (s == null) {
            return;
        }
        List<Entrant> all = new ArrayList<>(s.entries());
        if (all.isEmpty()) {
            endSession("CANCELLED", "No entries");
            return;
        }
        if (!plugin.locks().tryAcquire()) {
            plugin.timers().later(TimerManager.LOCK_DELAY, 20L, this::spin);
            return;
        }
        Entrant winner = all.get(ThreadLocalRandom.current().nextInt(all.size())); // decided before the wheel exists
        List<Entrant> ring = buildRing(all, winner);
        List<Integer> winnerSlots = new ArrayList<>();
        for (int i = 0; i < ring.size(); i++) {
            if (ring.get(i).uuid().equals(winner.uuid())) {
                winnerSlots.add(i);
            }
        }
        int winnerSlot = winnerSlots.get(ThreadLocalRandom.current().nextInt(winnerSlots.size()));

        plugin.heads().load(ring).whenComplete((profiles, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (sessions().session() != s) { // cancelled or shut down while skins loaded
                plugin.locks().release();
                return;
            }
            Map<UUID, PlayerProfile> safe = profiles != null ? profiles : new HashMap<>();
            List<ItemStack> heads = new ArrayList<>();
            for (Entrant e : ring) {
                heads.add(plugin.heads().build(e, safe));
            }
            CenterPiece piece = plugin.centerPieces().choose(s.test() ? s.forcedPiece() : null);
            BeamPainter painter = painterFor(piece, s);
            List<WheelLayout.Ring> layout = WheelLayout.rings(cfg(), ring.size());
            Location origin = s.origin() != null ? s.origin() : s.startSpot();
            Wheel wheel = new Wheel(plugin, origin, layout, winnerSlot, piece, painter);
            wheel.spawn(heads, piece == null ? null : plugin.centerPieces().item(piece));
            currentWheel = wheel;
            plugin.chunks().keep(wheel.center(), wheel.outerRadius());
            sessions().set(Phase.SPINNING);
            plugin.hud().spinning();

            String report = "Wheel: " + wheel.describe() + " | " + all.size() + " entrants";
            plugin.getLogger().info(report);
            if (s.test()) {
                // the [Settings] button: hover = what's enabled/disabled, click = open the menu (view-only during the spin)
                String line = plugin.messages().raw("test-report")
                        .replace("%settings%", plugin.messages().raw("settings-button").replace("%list%", plugin.toggles().hoverList()));
                for (Player p : audience()) {
                    p.sendMessage(plugin.messages().parse(line, "report", report));
                }
                plugin.messages().sendAll(audience(), "spinning");
            } else {
                plugin.messages().broadcast("spinning");
                Bukkit.getPluginManager().callEvent(new GiveawayEvents.Spin(piece == null ? "none" : piece.key()));
            }

            int ticks = Math.max(40, (int) Math.round(cfg().getDouble("settings.spin-seconds", 10) * 20));
            int hold = (int) Math.round(cfg().getDouble("effects.beam-seconds", 2.0) * 20);
            wheel.spin(ticks, this::audience, () -> wheel.hold(hold, this::audience, () -> finish(s, wheel, winner, all.size())));
        }));
    }

    private BeamPainter painterFor(CenterPiece piece, Session s) {
        if (piece == null || cfg().getDouble("effects.beam-seconds", 2.0) <= 0) {
            return null;
        }
        boolean perf = cfg().getBoolean("effects.performance-mode", false);
        if (piece.isMob()) {
            return MobBeams.painter(piece.mob(), null, perf); // hard lock: only this mob's beam
        }
        String beamSetting = s.test() && s.forcedBeam() != null ? s.forcedBeam() : plugin.beamSetting();
        BeamStyles.Style style = BeamStyles.choose(beamSetting);
        if (style == null) {
            style = BeamStyles.choose("random");
        }
        return new StylePainter(style, style.name(), perf);
    }

    /** Few entrants: heads repeat so the wheel looks full. Many: a sample that always includes the winner. */
    private List<Entrant> buildRing(List<Entrant> all, Entrant winner) {
        int maxHeads = Math.max(3, cfg().getInt("wheel.layout.max-heads", 80));
        int minSlots = Math.max(3, cfg().getInt("wheel.layout.min-slots", 12));
        List<Entrant> ring = new ArrayList<>();
        if (all.size() > maxHeads) {
            List<Entrant> others = new ArrayList<>(all);
            others.remove(winner);
            Collections.shuffle(others);
            ring.add(winner);
            ring.addAll(others.subList(0, maxHeads - 1));
            Collections.shuffle(ring);
        } else {
            int size = Math.max(all.size(), minSlots);
            List<Entrant> pool = new ArrayList<>(all);
            Collections.shuffle(pool);
            while (ring.size() < size) {
                ring.add(pool.get(ring.size() % pool.size()));
            }
        }
        return ring;
    }

    // ------------------------------------------------------------------ finish

    private void finish(Session s, Wheel wheel, Entrant winner, int total) {
        if (sessions().session() != s) {
            despawnLater(wheel, 1L);
            return;
        }
        sessions().set(Phase.FINISHED);
        plugin.hud().stop();
        String name = plugin.entries().displayName(winner);
        Collection<Player> participants = audience();
        Player host = sessions().hostPlayer();

        if (s.test()) {
            plugin.announcer().announce(name, s.prize(), participants, participants, false);
            Player tester = host;
            if (tester != null) {
                plugin.messages().send(tester, "test-winner", "winner", name);
                plugin.messages().send(tester, "test-effects");
                plugin.winSequence().preview(tester);
            }
        } else {
            plugin.announcer().announce(name, s.prize(), participants, participants, true);
            plugin.winSequence().start(onlineEntrants(s), winner.uuid(), host);
            boolean online = Bukkit.getPlayer(winner.uuid()) != null;
            if (!online) {
                // only staff are told the winner is offline
                plugin.messages().staff("winner-offline", "winner", name);
            } else {
                for (Player p : notifyList(s)) {
                    plugin.messages().send(p, "host-note", "winner", name);
                }
            }
            if (host == null && s.hostId() != null) {
                missedWinners.put(s.hostId(), name);
            }
            plugin.discord().post("winner", "winner", name, "prize", s.hasPrize() ? s.prize() : "-", "count", String.valueOf(total));
            plugin.history().record("WON", s.hostName(), s.prize(), total, name);
            Bukkit.getPluginManager().callEvent(new GiveawayEvents.Win(winner.uuid(), name, s.prize(), online));
        }
        plugin.effects().fireworks(wheel.center(), wheel.outerRadius());
        endSession(null, null);
        long despawn = Math.max(20L, Math.round(cfg().getDouble("settings.despawn-delay-seconds", 6) * 20));
        despawnLater(wheel, despawn);
    }

    private void despawnLater(Wheel wheel, long ticks) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            wheel.despawn();
            if (currentWheel == wheel) {
                currentWheel = null;
            }
            plugin.chunks().release();
            plugin.locks().release(); // the next spin may start now
        }, ticks);
    }

    // ------------------------------------------------------------------ cancel / test

    public void cancel(CommandSender sender) {
        Session s = sessions().session();
        if (s == null) {
            plugin.messages().send(sender, "no-giveaway");
            return;
        }
        if (s.test()) {
            if (!(sender instanceof Player p && s.isHost(p.getUniqueId())) && !plugin.roles().isManager(sender)) {
                plugin.messages().send(sender, "no-giveaway");
                return;
            }
        } else if (!plugin.roles().canControl(sender)) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        if (!sessions().phase().entriesOpen()) {
            plugin.messages().send(sender, "too-late");
            return;
        }
        if (s.test()) {
            plugin.messages().sendAll(audience(), "test-cancelled");
            endSession(null, null);
            return;
        }
        plugin.messages().broadcast("cancelled-by", "player", sender.getName());
        plugin.discord().post("cancelled", "reason", "cancelled by " + sender.getName());
        endSession("CANCELLED", "Cancelled by " + sender.getName());
    }

    /** /giveaway test [entries] [beam | center piece] - the real sequence with fake entrants, only the tester sees it. */
    public void test(Player player, int count, String arg) {
        if (sessions().running()) {
            plugin.messages().send(player, sessions().session().test() ? "test-busy" : "already-running");
            return;
        }
        if (plugin.locks().busy()) {
            plugin.messages().send(player, "wheel-busy");
            return;
        }
        Session s = new Session(player.getUniqueId(), player.getName(), "Test Prize", true, player.getLocation());
        for (int i = 1; i <= count; i++) {
            Entrant fake = new Entrant(UUID.randomUUID(), "Test" + i, false);
            s.fakeIds().add(fake.uuid());
            plugin.heads().markNoLookup(fake.uuid());
            s.entriesMap().put(fake.uuid(), fake);
        }
        String forced = describeForce(s, arg);
        sessions().begin(s);
        plugin.messages().send(player, "test-started", "count", String.valueOf(count), "forced", forced);
        plugin.hud().start();
        plugin.hud().refresh();
        beginCountdown(player);
    }

    /** The optional test argument: a center piece (block or mob head) or a beam name. */
    private String describeForce(Session s, String arg) {
        if (arg == null || arg.isBlank() || arg.equalsIgnoreCase("random")) {
            return "random";
        }
        MobType mob = MobType.parse(arg);
        CenterPiece piece = plugin.centerPieces().get(arg);
        if (piece == null && mob != null) {
            for (String key : plugin.centerPieces().keys()) {
                CenterPiece p = plugin.centerPieces().get(key);
                if (p.mob() == mob) {
                    piece = p;
                    break;
                }
            }
        }
        if (piece != null) {
            s.forcedPiece(piece.key());
            return "center " + piece.key();
        }
        if (BeamStyles.find(arg) != null) {
            s.forcedBeam(arg);
            // a library beam needs a block in the middle (mob heads use their own beam)
            for (String key : plugin.centerPieces().keys()) {
                if (!plugin.centerPieces().get(key).isMob()) {
                    s.forcedPiece(key);
                    break;
                }
            }
            return "beam " + arg;
        }
        return "random";
    }

    // ------------------------------------------------------------------ shared

    /** Ends the giveaway (not the wheel: it despawns on its own timer). result null = nothing to log. */
    private void endSession(String result, String reason) {
        Session s = sessions().session();
        plugin.hud().stop();
        plugin.timers().cancelAll();
        if (s != null && !s.test()) {
            if (result != null) {
                plugin.history().record(result, s.hostName(), s.prize(), s.count(), reason);
            }
            plugin.recovery().clearActive();
        }
        sessions().end();
        plugin.heads().clear();
    }

    /** onDisable: the running giveaway is aborted (the notice goes out after the restart). */
    public void shutdown() {
        Session s = sessions().session();
        if (s != null) {
            plugin.recovery().onShutdown(s);
        }
        plugin.timers().cancelAll();
        if (currentWheel != null) {
            currentWheel.despawn();
            currentWheel = null;
        }
        plugin.winSequence().endAll();
        plugin.chunks().release();
        plugin.locks().release();
        sessions().end();
    }

    /** Online entrants plus the host and whoever closed it. */
    public Collection<Player> audience() {
        Session s = sessions().session();
        Set<Player> set = new LinkedHashSet<>();
        if (s == null) {
            return set;
        }
        set.addAll(onlineEntrants(s));
        set.addAll(notifyList(s));
        return set;
    }

    private Collection<Player> onlineEntrants(Session s) {
        List<Player> out = new ArrayList<>();
        for (UUID id : s.entriesMap().keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    private Collection<Player> notifyList(Session s) {
        Set<Player> set = new LinkedHashSet<>();
        if (s.hostId() != null) {
            Player h = Bukkit.getPlayer(s.hostId());
            if (h != null) {
                set.add(h);
            }
        }
        if (s.closedBy() != null) {
            Player c = Bukkit.getPlayer(s.closedBy());
            if (c != null) {
                set.add(c);
            }
        }
        return set;
    }

    public void status(CommandSender sender) {
        Session s = sessions().session();
        if (s == null || (s.test() && !(sender instanceof Player p && s.isHost(p.getUniqueId())))) {
            plugin.messages().send(sender, "no-giveaway");
            return;
        }
        plugin.messages().send(sender, "status", "phase", sessions().phase().label(), "host", s.hostName(),
                "prize", s.hasPrize() ? s.prize() : "-", "count", s.test() ? "TEST" : String.valueOf(s.count()));
        if (plugin.roles().isStaff(sender) && !s.test() && s.count() > 0) {
            List<String> names = plugin.entries().names();
            plugin.messages().send(sender, "status-entries", "names", String.join(", ", names.subList(0, Math.min(40, names.size()))));
        }
    }

    public void deliverMissedWinner(Player player) {
        String winner = missedWinners.remove(player.getUniqueId());
        if (winner != null) {
            plugin.messages().send(player, "host-missed-winner", "winner", winner);
        }
    }
}
