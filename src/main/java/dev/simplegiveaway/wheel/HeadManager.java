/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import dev.simplegiveaway.players.Entrant;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Builds and caches the heads on the wheel. Java players get their real skin; Bedrock players get their
 * skin when the server can look it up, otherwise a plain Steve head. Also builds the textured mob heads
 * for the center piece.
 */
public final class HeadManager {
    private final SimpleGiveawayPlugin plugin;
    private final Map<UUID, CompletableFuture<PlayerProfile>> cache = new ConcurrentHashMap<>();
    private final Set<UUID> noLookup = ConcurrentHashMap.newKeySet();

    public HeadManager(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    /** Fake test entrants: plain head, never looked up. */
    public void markNoLookup(UUID id) {
        noLookup.add(id);
    }

    public void clear() {
        cache.clear();
        noLookup.clear();
    }

    /** Starts skin lookups early (at /gclose) so the wheel appears on time. */
    public void prefetch(Collection<Entrant> list) {
        for (Entrant e : list) {
            if (shouldLookUp(e)) {
                lookup(e);
            }
        }
    }

    private boolean shouldLookUp(Entrant e) {
        if (noLookup.contains(e.uuid())) {
            return false;
        }
        // Bedrock players: Floodgate gives them a linked Java skin when available; try it, fall back to Steve.
        return !e.bedrock() || plugin.configs().config().getBoolean("wheel.bedrock-skins", true);
    }

    private CompletableFuture<PlayerProfile> lookup(Entrant e) {
        return cache.computeIfAbsent(e.uuid(), id -> {
            String name = e.name().length() > 16 ? e.name().substring(0, 16) : e.name();
            PlayerProfile base = Bukkit.createPlayerProfile(e.uuid(), name.isEmpty() ? null : name);
            CompletableFuture<PlayerProfile> future = base.update().thenApply(p -> (PlayerProfile) p);
            return future.completeOnTimeout(base, 3, TimeUnit.SECONDS).exceptionally(ex -> base);
        });
    }

    @SuppressWarnings({"rawtypes"})
    public CompletableFuture<Map<UUID, PlayerProfile>> load(Collection<Entrant> list) {
        Map<UUID, CompletableFuture<PlayerProfile>> futures = new HashMap<>();
        for (Entrant e : list) {
            if (!shouldLookUp(e) || futures.containsKey(e.uuid())) {
                continue;
            }
            futures.put(e.uuid(), lookup(e));
        }
        return CompletableFuture.allOf(futures.values().toArray(new CompletableFuture[0])).thenApply(v -> {
            Map<UUID, PlayerProfile> out = new HashMap<>();
            futures.forEach((id, f) -> out.put(id, f.join()));
            return out;
        });
    }

    public ItemStack build(Entrant e, Map<UUID, PlayerProfile> profiles) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        PlayerProfile profile = profiles.get(e.uuid());
        // Bedrock players without a looked-up skin keep the plain Steve head (their Java profile would be blank).
        if (profile != null && (!e.bedrock() || profile.getTextures().getSkin() != null)) {
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwnerProfile(profile);
            head.setItemMeta(meta);
        }
        return head;
    }

    /**
     * A head with a custom skin texture (mob heads). Accepts a texture hash, a full
     * textures.minecraft.net URL, or a base64 "textures" value. Returns a plain head if it can't be read.
     */
    public ItemStack textured(String texture, String key) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        String url = toUrl(texture);
        if (url == null) {
            return head;
        }
        try {
            UUID id = UUID.nameUUIDFromBytes(("simplegiveaway:" + key).getBytes(StandardCharsets.UTF_8));
            PlayerProfile profile = Bukkit.createPlayerProfile(id, "sg_" + (key.length() > 13 ? key.substring(0, 13) : key));
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(URI.create(url).toURL());
            profile.setTextures(textures);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwnerProfile(profile);
            head.setItemMeta(meta);
        } catch (Exception ex) {
            plugin.getLogger().warning("Could not apply head texture for '" + key + "': " + ex.getMessage());
        }
        return head;
    }

    private static String toUrl(String texture) {
        if (texture == null || texture.isBlank()) {
            return null;
        }
        String t = texture.trim();
        if (t.startsWith("http://") || t.startsWith("https://")) {
            return t.replace("http://", "https://");
        }
        if (t.matches("[0-9a-fA-F]{40,80}")) {
            return "https://textures.minecraft.net/texture/" + t;
        }
        try { // base64 value: {"textures":{"SKIN":{"url":"..."}}}
            String json = new String(java.util.Base64.getDecoder().decode(t), StandardCharsets.UTF_8);
            int i = json.indexOf("http");
            if (i >= 0) {
                int end = json.indexOf('"', i);
                return json.substring(i, end > i ? end : json.length()).replace("http://", "https://");
            }
        } catch (IllegalArgumentException ignored) {
            // not base64
        }
        return null;
    }
}
