package sn.wotei.video.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

/** @param auteurFiable décidé au moment du signalement, et jamais recalculé */
public record Signalement(
        UUID id, UUID rencontreId, UUID auteurId, UUID cibleId, Motif motif, boolean auteurFiable, Instant creeLe) {
}
