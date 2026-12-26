package sn.jokko.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * @param auteurFiable décidé au moment du signalement, et jamais recalculé
 * @param noteImage    note de nudité, ou null quand c'est la personne qui a signalé
 */
public record Signalement(
        UUID id,
        UUID rencontreId,
        UUID auteurId,
        UUID cibleId,
        Motif motif,
        boolean auteurFiable,
        Double noteImage,
        Instant creeLe) {
}
