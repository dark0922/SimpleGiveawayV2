/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.display;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;

/**
 * Every chat message comes from messages.yml (MiniMessage format). Placeholders are passed as
 * key/value pairs and are inserted as plain text, so player names can never inject formatting.
 */
public final class Messages {
    public static final MiniMessage MM = MiniMessage.miniMessage();
    private final SimpleGiveawayPlugin plugin;

    public Messages(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public String raw(String key) {
        String raw = plugin.configs().messages().getString(key);
        return raw == null ? "<red>Missing message: " + key : raw;
    }

    /** False when the message is set to "" (turned off). */
    public boolean enabled(String key) {
        String raw = plugin.configs().messages().getString(key);
        return raw == null || !raw.isEmpty();
    }

    public Component get(String key, String... pairs) {
        return parse(raw(key), pairs);
    }

    public Component parse(String text, String... pairs) {
        TagResolver.Builder builder = TagResolver.builder();
        builder.resolver(Placeholder.parsed("prefix", plugin.configs().messages().getString("prefix", "")));
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            builder.resolver(Placeholder.unparsed(pairs[i], pairs[i + 1] == null ? "" : pairs[i + 1]));
        }
        return MM.deserialize(text, builder.build());
    }

    public void send(CommandSender to, String key, String... pairs) {
        if (enabled(key)) {
            to.sendMessage(get(key, pairs));
        }
    }

    /** Sends a message that may be a list of lines in messages.yml (one chat line each). */
    public void sendLines(CommandSender to, String key, String... pairs) {
        if (plugin.configs().messages().isList(key)) {
            for (String line : plugin.configs().messages().getStringList(key)) {
                to.sendMessage(parse(line, pairs));
            }
        } else {
            send(to, key, pairs);
        }
    }

    public void sendAll(Collection<? extends CommandSender> to, String key, String... pairs) {
        if (!enabled(key)) {
            return;
        }
        Component c = get(key, pairs);
        for (CommandSender s : to) {
            s.sendMessage(c);
        }
    }

    public void broadcast(String key, String... pairs) {
        if (enabled(key)) {
            Bukkit.broadcast(get(key, pairs));
        }
    }

    /** Sends to every online staff member (host, manager or admin permission). */
    public void staff(String key, String... pairs) {
        if (!enabled(key)) {
            return;
        }
        Component c = get(key, pairs);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.roles().isStaff(p)) {
                p.sendMessage(c);
            }
        }
    }
}
