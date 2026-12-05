/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.display;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.players.RoleManager;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * /giveaway help [page]. Commands are grouped by section (Player, Host, Manager, Testing, Admin) and
 * each player only sees the sections their permissions allow. Every command and the page arrows are
 * clickable. Everything is set in messages.yml under help-menu.
 */
public final class HelpMenu {
    private record Entry(String section, String usage, String fill, boolean run, String desc) { }

    private final SimpleGiveawayPlugin plugin;

    public HelpMenu(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean allowed(CommandSender s, String section) {
        RoleManager r = plugin.roles();
        return switch (section) {
            case "player" -> true;
            case "host" -> r.canHost(s);
            case "manager" -> r.isManager(s) || r.isAdmin(s);
            case "test" -> r.canTest(s);
            case "effects", "admin" -> r.isAdmin(s);
            default -> r.isAdmin(s);
        };
    }

    private List<Entry> entries(CommandSender sender) {
        List<Entry> out = new ArrayList<>();
        FileConfiguration m = plugin.configs().messages();
        for (Map<?, ?> map : m.getMapList("help-menu.commands")) {
            String section = str(map.get("section"), "player");
            if (!allowed(sender, section)) {
                continue;
            }
            String usage = str(map.get("usage"), "");
            if (usage.isEmpty()) {
                continue;
            }
            String fill = str(map.get("fill"), usage);
            boolean run = "run".equalsIgnoreCase(str(map.get("click"), "suggest"));
            out.add(new Entry(section, usage, fill, run, str(map.get("description"), "")));
        }
        return out;
    }

    private static String str(Object o, String fallback) {
        return o == null ? fallback : String.valueOf(o);
    }

    public void show(CommandSender sender, int requestedPage) {
        FileConfiguration m = plugin.configs().messages();
        List<Entry> list = entries(sender);
        int perPage = Math.max(3, m.getInt("help-menu.per-page", 7));
        int pages = Math.max(1, (int) Math.ceil(list.size() / (double) perPage));
        int page = Math.max(1, Math.min(pages, requestedPage));
        Messages msg = plugin.messages();

        sender.sendMessage(msg.parse(m.getString("help-menu.header", "<aqua><bold>Giveaway Help"),
                "page", String.valueOf(page), "pages", String.valueOf(pages)));

        int from = (page - 1) * perPage;
        int to = Math.min(list.size(), from + perPage);
        String lastSection = null;
        for (int i = from; i < to; i++) {
            Entry e = list.get(i);
            if (!e.section().equals(lastSection)) {
                lastSection = e.section();
                String name = m.getString("help-menu.sections." + e.section(), e.section());
                sender.sendMessage(msg.parse(m.getString("help-menu.section", "<yellow><name>"), "name", name));
            }
            String template = m.getString("help-menu.line", "<aqua><usage></aqua> <white><desc>");
            String hover = m.getString(e.run() ? "help-menu.hover-run" : "help-menu.hover-suggest", "Click");
            String text = template
                    .replace("%action%", e.run() ? "run_command" : "suggest_command")
                    .replace("%fill%", e.fill().replace("'", "\\'"));
            sender.sendMessage(msg.parse(text, "usage", e.usage(), "desc", e.desc(), "hover", hover));
        }

        if (pages > 1) {
            String prev = page > 1
                    ? m.getString("help-menu.nav-prev", "<aqua>« Prev").replace("%page%", String.valueOf(page - 1))
                    : m.getString("help-menu.nav-prev-off", "<dark_gray>« Prev");
            String next = page < pages
                    ? m.getString("help-menu.nav-next", "<aqua>Next »").replace("%page%", String.valueOf(page + 1))
                    : m.getString("help-menu.nav-next-off", "<dark_gray>Next »");
            String nav = m.getString("help-menu.nav", "%prev% <gray>Page <page>/<pages></gray> %next%")
                    .replace("%prev%", prev).replace("%next%", next);
            sender.sendMessage(msg.parse(nav, "page", String.valueOf(page), "pages", String.valueOf(pages)));
        }
        sender.sendMessage(msg.parse(m.getString("help-menu.footer", "")));
    }

    /** How many pages this sender has (for tab completion). */
    public int pages(CommandSender sender) {
        int perPage = Math.max(3, plugin.configs().messages().getInt("help-menu.per-page", 7));
        return Math.max(1, (int) Math.ceil(entries(sender).size() / (double) perPage));
    }
}
