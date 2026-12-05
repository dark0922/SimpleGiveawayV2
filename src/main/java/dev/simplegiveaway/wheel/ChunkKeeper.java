/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.wheel;

import dev.simplegiveaway.SimpleGiveawayPlugin;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps every chunk under the wheel loaded from the moment it spawns until it is removed, so the wheel
 * can't unload mid-spin if everyone walks away.
 */
public final class ChunkKeeper {
    private final SimpleGiveawayPlugin plugin;
    private final List<Chunk> held = new ArrayList<>();

    public ChunkKeeper(SimpleGiveawayPlugin plugin) {
        this.plugin = plugin;
    }

    public void keep(Location center, double radius) {
        release();
        World world = center.getWorld();
        if (world == null) {
            return;
        }
        int r = (int) Math.ceil(radius + 4);
        int minX = (center.getBlockX() - r) >> 4;
        int maxX = (center.getBlockX() + r) >> 4;
        int minZ = (center.getBlockZ() - r) >> 4;
        int maxZ = (center.getBlockZ() + r) >> 4;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                Chunk chunk = world.getChunkAt(x, z);
                if (chunk.addPluginChunkTicket(plugin)) {
                    held.add(chunk);
                }
            }
        }
        plugin.debug().log("Chunk Keeper: holding " + held.size() + " chunk(s)");
    }

    public void release() {
        for (Chunk chunk : held) {
            chunk.removePluginChunkTicket(plugin);
        }
        held.clear();
    }
}
