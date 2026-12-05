/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.command;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.players.RoleManager;
import dev.simplegiveaway.wheel.BeamStyles;
import dev.simplegiveaway.wheel.MobType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Command Manager: checks permissions and hands each request to the right manager. It does no giveaway
 * work itself. Also the Tab Completer (only shows what the player is allowed to use).
 */
public final class GiveawayCommand implements TabExecutor {
    private final SimpleGiveawayPlugin plugin;
    private final EffectsCommands effects;

    public GiveawayCommand(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
        this.effects = new EffectsCommands(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        switch (name) {
            case "gstart" -> run(sender, "start", args);
            case "genter" -> run(sender, "enter", args);
            case "gleave" -> run(sender, "leave", args);
            case "gstatus" -> run(sender, "status", args);
            case "gclose" -> run(sender, "close", args);
            case "gcancel" -> run(sender, "cancel", args);
            case "gtest" -> run(sender, "test", args);
            case "gremove" -> run(sender, "remove", args);
            default -> {
                if (args.length == 0) {
                    run(sender, "help", args);
                } else {
                    run(sender, args[0].toLowerCase(Locale.ROOT), Arrays.copyOfRange(args, 1, args.length));
                }
            }
        }
        return true;
    }

    private void run(CommandSender sender, String sub, String[] args) {
        RoleManager roles = plugin.roles();
        switch (sub) {
            case "help" -> {
                int page = 1;
                if (args.length > 0) {
                    try {
                        page = Integer.parseInt(args[0]);
                    } catch (NumberFormatException ignored) {
                        // page 1
                    }
                }
                plugin.help().show(sender, page);
            }
            case "start" -> {
                Player p = player(sender);
                if (p == null) {
                    return;
                }
                if (!roles.canHost(p)) {
                    deny(sender);
                    return;
                }
                String prize = String.join(" ", args).trim();
                int max = plugin.getConfig().getInt("settings.max-prize-length", 64);
                if (prize.length() > max) {
                    prize = prize.substring(0, max);
                }
                plugin.sequence().start(p, prize);
            }
            case "enter", "join" -> {
                Player p = player(sender);
                if (p == null) {
                    return;
                }
                if (!roles.canEnter(p)) {
                    deny(sender);
                    return;
                }
                plugin.entries().enter(p);
            }
            case "leave", "withdraw" -> {
                Player p = player(sender);
                if (p == null) {
                    return;
                }
                if (!roles.canEnter(p)) {
                    deny(sender);
                    return;
                }
                plugin.entries().leave(p);
            }
            case "status" -> plugin.sequence().status(sender);
            case "close" -> plugin.sequence().close(sender);
            case "cancel" -> plugin.sequence().cancel(sender);
            case "remove" -> {
                if (args.length < 1) {
                    plugin.messages().send(sender, "usage", "usage", "/giveaway remove <player>");
                    return;
                }
                plugin.entries().remove(sender, args[0]);
            }
            case "test" -> test(sender, args);
            case "beam" -> beam(sender, args);
            case "block", "center" -> block(sender, args);
            case "history" -> {
                if (!roles.isAdmin(sender) && !roles.isManager(sender)) {
                    deny(sender);
                    return;
                }
                int n = 10;
                if (args.length > 0) {
                    try {
                        n = Math.max(1, Math.min(50, Integer.parseInt(args[0])));
                    } catch (NumberFormatException ignored) {
                        // keep 10
                    }
                }
                plugin.history().show(sender, n);
            }
            case "reload" -> reload(sender);
            case "discord" -> {
                if (!roles.isAdmin(sender)) {
                    deny(sender);
                    return;
                }
                if (args.length > 0 && args[0].equalsIgnoreCase("test")) {
                    plugin.discord().test(sender);
                } else {
                    plugin.messages().send(sender, "usage", "usage", "/giveaway discord test");
                }
            }
            default -> {
                if (!effects.handle(sender, sub, args)) {
                    plugin.messages().send(sender, "unknown-command");
                }
            }
        }
    }

    private void test(CommandSender sender, String[] args) {
        Player p = player(sender);
        if (p == null) {
            return;
        }
        if (!plugin.roles().canTest(p)) {
            deny(sender);
            return;
        }
        int count = 10;
        String arg = null;
        int i = 0;
        if (args.length > 0) {
            try {
                count = Integer.parseInt(args[0]);
                i = 1;
            } catch (NumberFormatException ignored) {
                // first argument is a beam / center piece name
            }
        }
        if (args.length > i) {
            arg = args[i];
        }
        count = Math.max(1, Math.min(200, count));
        plugin.sequence().test(p, count, arg);
    }

    private void beam(CommandSender sender, String[] args) {
        if (!plugin.roles().canTest(sender)) {
            deny(sender);
            return;
        }
        if (args.length == 0) {
            plugin.messages().send(sender, "beam-list", "current", plugin.beamSetting(), "count", String.valueOf(BeamStyles.count()));
            return;
        }
        String pick = args[0].toLowerCase(Locale.ROOT);
        if (!pick.equals("random") && BeamStyles.find(pick) == null) {
            plugin.messages().send(sender, "beam-unknown", "beam", args[0]);
            return;
        }
        plugin.beamSetting(pick);
        plugin.messages().send(sender, "beam-set", "beam", pick);
    }

    private void block(CommandSender sender, String[] args) {
        if (!plugin.roles().canTest(sender)) {
            deny(sender);
            return;
        }
        if (args.length == 0) {
            plugin.messages().send(sender, "block-list", "current", plugin.centerPieces().forced(),
                    "blocks", plugin.centerPieces().odds());
            return;
        }
        if (!plugin.centerPieces().force(args[0])) {
            plugin.messages().send(sender, "block-unknown", "block", args[0],
                    "blocks", String.join(", ", plugin.centerPieces().keys()));
            return;
        }
        plugin.messages().send(sender, "block-set", "block", plugin.centerPieces().forced());
    }

    /** Reload Safeguard: blocked while a giveaway runs or a wheel is up; broken YAML is rejected. */
    private void reload(CommandSender sender) {
        if (!plugin.roles().isAdmin(sender)) {
            deny(sender);
            return;
        }
        if (plugin.sessions().running() || plugin.locks().busy()) {
            plugin.messages().send(sender, "reload-blocked");
            return;
        }
        String error = plugin.configs().reloadSafely();
        if (error != null) {
            plugin.messages().send(sender, "reload-failed", "error", error);
            return;
        }
        plugin.afterReload();
        plugin.messages().send(sender, "reloaded");
        for (String warning : plugin.configs().warnings()) {
            plugin.messages().send(sender, "reload-warning", "warning", warning);
        }
    }

    private Player player(CommandSender sender) {
        if (sender instanceof Player p) {
            return p;
        }
        plugin.messages().send(sender, "players-only");
        return null;
    }

    private void deny(CommandSender sender) {
        plugin.messages().send(sender, "no-permission");
    }

    // ------------------------------------------------------------------ tab completion

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        RoleManager roles = plugin.roles();
        if (name.equals("gtest")) {
            return filter(testOptions(args.length), args.length == 0 ? "" : args[args.length - 1], roles.canTest(sender));
        }
        if (name.equals("gremove")) {
            return filter(plugin.entries().names(), args.length == 0 ? "" : args[args.length - 1], roles.canControl(sender));
        }
        if (!name.equals("giveaway")) {
            return List.of();
        }
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("help", "enter", "leave", "status"));
            if (roles.canHost(sender)) {
                subs.addAll(List.of("start", "close", "cancel", "remove"));
            }
            if (roles.canTest(sender)) {
                subs.addAll(List.of("test", "beam", "block"));
            }
            if (roles.isAdmin(sender) || roles.isManager(sender)) {
                subs.add("history");
            }
            if (roles.isAdmin(sender)) {
                subs.addAll(List.of("toggles", "enable", "disable", "set", "reload", "discord"));
            }
            return filter(subs, args[0], true);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        String last = args[args.length - 1];
        return switch (sub) {
            case "test" -> filter(testOptions(args.length - 1), last, roles.canTest(sender));
            case "beam" -> args.length == 2 ? filter(withRandom(BeamStyles.names()), last, roles.canTest(sender)) : List.of();
            case "block" -> args.length == 2 ? filter(blockOptions(), last, roles.canTest(sender)) : List.of();
            case "remove" -> args.length == 2 ? filter(plugin.entries().names(), last, roles.canControl(sender)) : List.of();
            case "discord" -> args.length == 2 ? filter(List.of("test"), last, roles.isAdmin(sender)) : List.of();
            case "history" -> args.length == 2 ? filter(List.of("5", "10", "25"), last, true) : List.of();
            case "start" -> args.length == 2 ? List.of("<prize>") : List.of();
            case "help" -> {
                List<String> pages = new ArrayList<>();
                for (int i = 1; i <= plugin.help().pages(sender); i++) {
                    pages.add(String.valueOf(i));
                }
                yield args.length == 2 ? filter(pages, last, true) : List.of();
            }
            default -> {
                List<String> fx = effects.complete(sender, sub, args);
                yield fx == null ? List.of() : filter(fx, last, true);
            }
        };
    }

    /** position 1: entry counts or a name; position 2: center pieces, mob names and beams. */
    private List<String> testOptions(int position) {
        if (position <= 1) {
            List<String> out = new ArrayList<>(List.of("5", "10", "20", "30", "50"));
            out.addAll(pieceNames());
            return out;
        }
        if (position == 2) {
            List<String> out = new ArrayList<>(pieceNames());
            out.addAll(BeamStyles.names());
            return out;
        }
        return List.of();
    }

    private List<String> pieceNames() {
        List<String> out = new ArrayList<>(List.of("random"));
        out.addAll(plugin.centerPieces().keys());
        for (MobType m : MobType.values()) {
            String n = m.name().toLowerCase(Locale.ROOT).replace("_", "");
            if (!out.contains(n)) {
                out.add(n);
            }
        }
        return out;
    }

    private List<String> blockOptions() {
        List<String> out = new ArrayList<>(List.of("random", "none"));
        out.addAll(plugin.centerPieces().keys());
        return out;
    }

    private static List<String> withRandom(List<String> list) {
        List<String> out = new ArrayList<>(List.of("random"));
        out.addAll(list);
        return out;
    }

    private static List<String> filter(List<String> options, String typed, boolean allowed) {
        if (!allowed) {
            return List.of();
        }
        String t = typed == null ? "" : typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(t)).limit(80).collect(Collectors.toList());
    }
}
