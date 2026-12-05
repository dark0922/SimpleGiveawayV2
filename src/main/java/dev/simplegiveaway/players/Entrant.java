/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.players;

import java.util.UUID;

/** One player in a giveaway. Stored by UUID, so leaving, rejoining and name changes don't matter. */
public record Entrant(UUID uuid, String name, boolean bedrock) {
}
