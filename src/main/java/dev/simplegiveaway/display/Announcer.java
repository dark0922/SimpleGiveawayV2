/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.display;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The winner announcement. The message always says the same thing (who won, and the prize), but it is
 * shown in one of many styles from announcements.yml: random, fixed or rotating.
 */
public final class Announcer {
    private final SimpleGiveawayPlugin plugin;
    private int rotateIndex;
    private String lastRandom = "";

    public Announcer(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public List<String> styleNames() {
        List<String> out = new ArrayList<>();
        ConfigurationSection styles = plugin.configs().announcements().getConfigurationSection("styles");
        if (styles == null) {
            return out;
        }
        for (String key : styles.getKeys(false)) {
            if (styles.getBoolean(key + ".enabled", true)) {
                out.add(key);
            }
        }
        return out;
    }

    private String pickStyle() {
        FileConfiguration a = plugin.configs().announcements();
        List<String> names = styleNames();
        if (names.isEmpty()) {
            return null;
        }
        String mode = String.valueOf(a.getString("mode", "random")).toLowerCase();
        switch (mode) {
            case "fixed" -> {
                String fixed = a.getString("fixed-style", "classic");
                return names.contains(fixed) ? fixed : names.get(0);
            }
            case "rotate" -> {
                String pick = names.get(rotateIndex % names.size());
                rotateIndex++;
                return pick;
            }
            default -> {
                List<String> pool = new ArrayList<>(names);
                if (pool.size() > 1) {
                    pool.remove(lastRandom);
                }
                String pick = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
                lastRandom = pick;
                return pick;
            }
        }
    }

    /**
     * Chat goes to everyone (or just the tester in a test); the title goes to participants and the host.
     */
    public void announce(String winner, String prize, Collection<Player> chatAudience, Collection<Player> titleAudience, boolean everyone) {
        String style = pickStyle();
        String prizeText = prize == null || prize.isBlank()
                ? plugin.configs().announcements().getString("no-prize-text", "the giveaway") : prize;
        String[] pairs = {"winner", winner, "winner_sc", SmallCaps.of(winner), "prize", prizeText, "prize_sc", SmallCaps.of(prizeText)};

        List<String> chat;
        String title;
        String subtitle;
        if (style == null) {
            chat = List.of("<prefix><gold>Congrats <winner>! <winner> won <prize>!");
            title = "<gold><bold><winner></bold>";
            subtitle = "<gray>won <yellow><prize>";
        } else {
            ConfigurationSection s = plugin.configs().announcements().getConfigurationSection("styles." + style);
            chat = s.isList("chat") ? s.getStringList("chat") : List.of(String.valueOf(s.getString("chat", "")));
            title = s.getString("title", "<gold><bold><winner></bold>");
            subtitle = s.getString("subtitle", "<gray>won <yellow><prize>");
        }
        plugin.debug().log("Winner announcement style: " + style);

        for (String line : chat) {
            if (line == null || line.isEmpty()) {
                continue;
            }
            Component c = plugin.messages().parse(line, pairs);
            if (everyone) {
                Bukkit.broadcast(c);
            } else {
                for (Player p : chatAudience) {
                    p.sendMessage(c);
                }
            }
        }
        if (plugin.configs().config().getBoolean("effects.title", true)) {
            Title screen = Title.title(plugin.messages().parse(title, pairs), plugin.messages().parse(subtitle, pairs),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(5), Duration.ofSeconds(1)));
            for (Player p : titleAudience) {
                p.showTitle(screen);
            }
        }
    }
}
