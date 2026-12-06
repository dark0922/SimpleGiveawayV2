/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway;

import dev.simplegiveaway.command.GiveawayCommand;
import dev.simplegiveaway.core.LockManager;
import dev.simplegiveaway.core.SequenceManager;
import dev.simplegiveaway.core.SessionManager;
import dev.simplegiveaway.core.TimerManager;
import dev.simplegiveaway.data.AbortManager;
import dev.simplegiveaway.data.ConfigManager;
import dev.simplegiveaway.data.DebugLog;
import dev.simplegiveaway.data.HistoryManager;
import dev.simplegiveaway.display.Announcer;
import dev.simplegiveaway.display.HelpMenu;
import dev.simplegiveaway.display.HudManager;
import dev.simplegiveaway.display.Messages;
import dev.simplegiveaway.effects.EffectsManager;
import dev.simplegiveaway.effects.SettingsManager;
import dev.simplegiveaway.effects.SoundManager;
import dev.simplegiveaway.effects.ToggleManager;
import dev.simplegiveaway.effects.WinSequenceManager;
import dev.simplegiveaway.integrations.DiscordManager;
import dev.simplegiveaway.integrations.UpdateChecker;
import dev.simplegiveaway.listeners.ConnectionListener;
import dev.simplegiveaway.listeners.ProtectionListener;
import dev.simplegiveaway.listeners.SettingsGuiListener;
import dev.simplegiveaway.listeners.SettingsListener;
import dev.simplegiveaway.players.EntryManager;
import dev.simplegiveaway.players.RoleManager;
import dev.simplegiveaway.wheel.BeamStyles;
import dev.simplegiveaway.wheel.CenterPieceManager;
import dev.simplegiveaway.wheel.ChunkKeeper;
import dev.simplegiveaway.wheel.HeadManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * Simple Giveaway V2. This class only wires the managers together; each one owns a single job
 * (see the V2 spec). The wheel itself makes no decisions.
 */
public final class SimpleGiveawayPlugin extends JavaPlugin {
    public static final String WHEEL_TAG = "simplegiveaway_wheel";

    private ConfigManager configs;
    private DebugLog debug;
    private Messages messages;
    private SoundManager sounds;
    private RoleManager roles;
    private SessionManager sessions;
    private LockManager locks;
    private TimerManager timers;
    private EntryManager entries;
    private SequenceManager sequence;
    private HudManager hud;
    private Announcer announcer;
    private EffectsManager effects;
    private HeadManager heads;
    private CenterPieceManager centerPieces;
    private ChunkKeeper chunks;
    private AbortManager recovery;
    private HistoryManager history;
    private DiscordManager discord;
    private HelpMenu help;
    private UpdateChecker updates;
    private ToggleManager toggles;
    private SettingsManager settings;
    private WinSequenceManager winSequence;
    private String beamSetting = "random";

    @Override
    public void onEnable() {
        configs = new ConfigManager(this);
        debug = new DebugLog(this);
        for (String note : configs.loadAll()) {
            getLogger().info("[config] " + note);
        }
        messages = new Messages(this);
        sounds = new SoundManager(this);
        toggles = new ToggleManager(this);
        settings = new SettingsManager(this);
        winSequence = new WinSequenceManager(this);
        roles = new RoleManager(this);
        sessions = new SessionManager(this);
        locks = new LockManager();
        timers = new TimerManager(this);
        entries = new EntryManager(this);
        hud = new HudManager(this);
        announcer = new Announcer(this);
        effects = new EffectsManager(this);
        heads = new HeadManager(this);
        centerPieces = new CenterPieceManager(this);
        chunks = new ChunkKeeper(this);
        history = new HistoryManager(this);
        recovery = new AbortManager(this);
        discord = new DiscordManager(this);
        help = new HelpMenu(this);
        updates = new UpdateChecker(this);
        sequence = new SequenceManager(this);
        afterReload();

        removeLeftoverWheels(); // anything a crash left in loaded chunks
        recovery.onStartup();

        GiveawayCommand handler = new GiveawayCommand(this);
        for (String name : List.of("giveaway", "gstart", "genter", "gleave", "gstatus", "gclose", "gcancel", "gtest", "gremove")) {
            PluginCommand command = getCommand(name);
            if (command != null) {
                command.setExecutor(handler);
                command.setTabCompleter(handler);
            }
        }
        Bukkit.getPluginManager().registerEvents(new ConnectionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ProtectionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new SettingsListener(this), this);
        Bukkit.getPluginManager().registerEvents(new SettingsGuiListener(), this);
        updates.start();

        getLogger().info("Simple Giveaway " + getPluginMeta().getVersion() + " by dark0922 ready. Center pieces: "
                + String.join(", ", centerPieces.keys()) + " | " + BeamStyles.count() + " library beams | "
                + announcer.styleNames().size() + " announcement styles");
    }

    @Override
    public void onDisable() {
        if (sequence != null) {
            sequence.shutdown();
        }
        removeLeftoverWheels();
    }

    /** Re-reads everything that caches config values (startup and /giveaway reload). */
    public void afterReload() {
        centerPieces.load();
        beamSetting = String.valueOf(getConfig().getString("wheel.beam", "random"));
    }

    /** Wheel stands are non-persistent; this also clears any still in loaded chunks. */
    private void removeLeftoverWheels() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getScoreboardTags().contains(WHEEL_TAG)) {
                    entity.remove();
                    removed++;
                }
            }
        }
        if (removed > 0) {
            getLogger().info("Removed " + removed + " leftover wheel piece(s)");
        }
    }

    public ConfigManager configs() { return configs; }
    public DebugLog debug() { return debug; }
    public Messages messages() { return messages; }
    public SoundManager sounds() { return sounds; }
    public RoleManager roles() { return roles; }
    public SessionManager sessions() { return sessions; }
    public LockManager locks() { return locks; }
    public TimerManager timers() { return timers; }
    public EntryManager entries() { return entries; }
    public SequenceManager sequence() { return sequence; }
    public HudManager hud() { return hud; }
    public Announcer announcer() { return announcer; }
    public EffectsManager effects() { return effects; }
    public HeadManager heads() { return heads; }
    public CenterPieceManager centerPieces() { return centerPieces; }
    public ChunkKeeper chunks() { return chunks; }
    public AbortManager recovery() { return recovery; }
    public HistoryManager history() { return history; }
    public DiscordManager discord() { return discord; }
    public HelpMenu help() { return help; }
    public UpdateChecker updates() { return updates; }
    public ToggleManager toggles() { return toggles; }
    public SettingsManager settings() { return settings; }
    public WinSequenceManager winSequence() { return winSequence; }

    public String beamSetting() { return beamSetting; }
    public void beamSetting(String value) { this.beamSetting = value; }
}
