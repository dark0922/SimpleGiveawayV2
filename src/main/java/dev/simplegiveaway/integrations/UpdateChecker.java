/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.integrations;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks GitHub for the latest Release of the plugin (on startup and every 12 hours). When a newer
 * version is out, the console says so and admins get a clickable download link when they join.
 * Server owners can turn it off with update-checker.enabled: false.
 */
public final class UpdateChecker {
    private static final Pattern TAG = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern URL = Pattern.compile("\"html_url\"\\s*:\\s*\"(https://github\\.com/[^\"]+/releases/[^\"]+)\"");

    private final SimpleGiveawayPlugin plugin;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private volatile String latest;      // e.g. "2.0.1", null until a newer version is found
    private volatile String downloadUrl;
    private volatile boolean upToDate;   // true once a check confirmed this is the latest release

    public UpdateChecker(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("update-checker.enabled", true);
    }

    /** Starts the check now and repeats it every 12 hours. */
    public void start() {
        if (!enabled()) {
            return;
        }
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::check, 20L * 10, 20L * 60 * 60 * 12);
    }

    private void check() {
        if (!enabled()) {
            return;
        }
        String repo = plugin.getConfig().getString("update-checker.repository", "dark0922/SimpleGiveawayV2");
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/" + repo + "/releases/latest"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "SimpleGiveaway-UpdateChecker")
                    .GET().build();
        } catch (IllegalArgumentException e) {
            plugin.debug().log("Update check skipped: bad repository '" + repo + "'");
            return;
        }
        try {
            HttpResponse<String> res = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                // 404 = no release published yet (or the repo is private): nothing to report
                plugin.debug().log("Update check: GitHub answered HTTP " + res.statusCode());
                return;
            }
            Matcher tag = TAG.matcher(res.body());
            if (!tag.find()) {
                return;
            }
            String remote = clean(tag.group(1));
            String current = clean(plugin.getPluginMeta().getVersion());
            if (compare(remote, current) <= 0) {
                upToDate = true;
                latest = null;
                plugin.getLogger().info("Plugin is up to date (" + current + ") Giveaway Ready ✔");
                return;
            }
            Matcher url = URL.matcher(res.body());
            String link = url.find() ? url.group(1) : "https://github.com/" + repo + "/releases/latest";
            upToDate = false;
            boolean firstTime = latest == null || !latest.equals(remote);
            latest = remote;
            downloadUrl = link;
            if (firstTime) {
                plugin.getLogger().warning("A new version of Simple Giveaway is available: " + remote
                        + " (you have " + current + "). Download: " + link);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        notify(p);
                    }
                });
            }
        } catch (Exception e) {
            plugin.debug().log("Update check failed: " + e.getMessage());
        }
    }

    /**
     * The admin join line. Returns true if it sent one:
     *   up to date -> "Plugin is up to date (2.0.1) Giveaway Ready ✔"
     *   outdated   -> the update line with the download link
     * Returns false if the check hasn't finished yet / no release, so the normal System Ready line is used.
     */
    public boolean status(Player p) {
        if (!enabled() || !plugin.getConfig().getBoolean("update-checker.notify-admins", true) || !plugin.roles().isAdmin(p)) {
            return false;
        }
        if (latest != null) {
            notify(p);
            return true;
        }
        if (upToDate) {
            String raw = plugin.messages().raw("staff.ready-up-to-date").replace("%settings%", settingsButton());
            p.sendMessage(plugin.messages().parse(raw, "current", clean(plugin.getPluginMeta().getVersion())));
            return true;
        }
        return false;
    }

    /** Tells an admin about the update (called on join and when a new version is first found). */
    public void notify(Player p) {
        if (latest == null || !enabled() || !plugin.getConfig().getBoolean("update-checker.notify-admins", true)
                || !plugin.roles().isAdmin(p)) {
            return;
        }
        if (!plugin.messages().enabled("update-available")) {
            return;
        }
        // the link goes inside a click tag, so it is filled in as text (it always comes from github.com)
        String raw = plugin.messages().raw("update-available").replace("%url%", downloadUrl.replace("'", ""))
                .replace("%settings%", settingsButton());
        p.sendMessage(plugin.messages().parse(raw, "latest", latest, "current", clean(plugin.getPluginMeta().getVersion())));
    }

    /** The [Settings] button: hover shows what's enabled/disabled, click opens /giveaway settings. */
    private String settingsButton() {
        return plugin.messages().raw("settings-button").replace("%list%", plugin.toggles().hoverList());
    }

    private static String clean(String v) {
        if (v == null) {
            return "0";
        }
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        return s;
    }

    /** Compares versions like 2.0.10 and 2.0.9 number by number. */
    static int compare(String a, String b) {
        String[] x = a.split("[.\\-+]");
        String[] y = b.split("[.\\-+]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? num(x[i]) : 0;
            int q = i < y.length ? num(y[i]) : 0;
            if (p != q) {
                return Integer.compare(p, q);
            }
        }
        return 0;
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
