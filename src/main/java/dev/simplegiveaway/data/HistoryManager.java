/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.data;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** history.log: one line per giveaway (host, prize, entries, winner or why it ended). /giveaway history shows the latest. */
public final class HistoryManager {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final SimpleGiveawayPlugin plugin;

    public HistoryManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    private Path file() {
        return plugin.getDataFolder().toPath().resolve("history.log");
    }

    /** result: WON, CANCELLED or ABORTED. outcome: the winner's name, or the reason. */
    public void record(String result, String host, String prize, int entries, String outcome) {
        if (!plugin.getConfig().getBoolean("history.enabled", true)) {
            return;
        }
        String line = line(result, host, prize, entries, outcome);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(line));
    }

    /** Same as record, but writes right away (used while the server is shutting down). */
    public void recordNow(String result, String host, String prize, int entries, String outcome) {
        if (plugin.getConfig().getBoolean("history.enabled", true)) {
            write(line(result, host, prize, entries, outcome));
        }
    }

    private String line(String result, String host, String prize, int entries, String outcome) {
        return String.join(" | ", LocalDateTime.now().format(TIME), result, clean(host),
                prize == null || prize.isBlank() ? "-" : clean(prize), String.valueOf(entries), clean(outcome)) + System.lineSeparator();
    }

    private void write(String line) {
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not write history.log: " + e.getMessage());
        }
    }

    private static String clean(String s) {
        return s == null ? "-" : s.replace('|', '/').replace('\n', ' ');
    }

    public void show(CommandSender sender, int amount) {
        Path file = file();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<String> lines;
            try {
                lines = Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : List.of();
            } catch (IOException e) {
                lines = List.of();
            }
            List<String> last = lines.subList(Math.max(0, lines.size() - amount), lines.size());
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (last.isEmpty()) {
                    plugin.messages().send(sender, "history-empty");
                    return;
                }
                plugin.messages().send(sender, "history-header", "count", String.valueOf(last.size()));
                for (int i = last.size() - 1; i >= 0; i--) {
                    String[] p = last.get(i).split(" \\| ", -1);
                    if (p.length < 6) {
                        continue;
                    }
                    plugin.messages().send(sender, "history-line", "time", p[0], "result", p[1], "host", p[2],
                            "prize", p[3], "count", p[4], "outcome", p[5]);
                }
            });
        });
    }
}
