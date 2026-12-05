package dev.simplegiveaway.players;

import java.util.UUID;

/** One player in a giveaway. Stored by UUID, so leaving, rejoining and name changes don't matter. */
public record Entrant(UUID uuid, String name, boolean bedrock) {
}
