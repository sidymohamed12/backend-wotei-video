package sn.wotei.video.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

/** @param rang 1 pour la première sanction, 2 pour la deuxième, 3 pour les suivantes */
public record Sanction(UUID id, UUID visiteurId, int rang, Instant debut, Instant fin) {
}
