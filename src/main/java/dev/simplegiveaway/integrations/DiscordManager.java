/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.integrations;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Consumer;

/**
 * Posts giveaway updates to a Discord channel through a webhook (no bot needed). Off by default: an
 * admin pastes the webhook link into config.yml (discord.webhook-url), sets enabled: true, then /giveaway reload.
 */
public final class DiscordManager {
    private final SimpleGiveawayPlugin plugin;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public DiscordManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    private ConfigurationSection cfg() {
        return plugin.getConfig().getConfigurationSection("discord");
    }

    private boolean ready() {
        ConfigurationSection c = cfg();
        return c != null && c.getBoolean("enabled", false) && !url().isBlank();
    }

    private String url() {
        ConfigurationSection c = cfg();
        return c == null ? "" : String.valueOf(c.getString("webhook-url", "")).trim();
    }

    /** type: started, closed, winner, cancelled. Uses the text from discord.messages.<type>. */
    public void post(String type, String... pairs) {
        if (!ready() || !cfg().getBoolean("send." + type, true)) {
            return;
        }
        String text = cfg().getString("messages." + type, "");
        if (text == null || text.isBlank()) {
            return;
        }
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            text = text.replace("{" + pairs[i] + "}", pairs[i + 1] == null ? "" : pairs[i + 1]);
        }
        send(text, null);
    }

    /** /giveaway discord test */
    public void test(CommandSender sender) {
        if (url().isBlank()) {
            plugin.messages().send(sender, "discord-not-set");
            return;
        }
        send(cfg().getString("messages.test", "Simple Giveaway test message: the webhook works!"), ok ->
                Bukkit.getScheduler().runTask(plugin, () -> plugin.messages().send(sender, ok ? "discord-test-sent" : "discord-test-failed")));
    }

    private void send(String content, Consumer<Boolean> done) {
        String name = cfg() == null ? "Giveaway" : cfg().getString("username", "Giveaway");
        String json = "{\"username\":\"" + escape(name) + "\",\"content\":\"" + escape(content)
                + "\",\"allowed_mentions\":{\"parse\":[]}}";
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(url()))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Discord webhook URL is not valid: " + e.getMessage());
            if (done != null) {
                done.accept(false);
            }
            return;
        }
        http.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((res, err) -> {
            boolean ok = err == null && res != null && res.statusCode() / 100 == 2;
            if (!ok) {
                plugin.getLogger().warning("Discord webhook failed: " + (err != null ? err.getMessage() : "HTTP " + res.statusCode()));
            }
            if (done != null) {
                done.accept(ok);
            }
        });
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> { }
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }
}
