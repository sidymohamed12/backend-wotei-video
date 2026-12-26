package sn.jokko.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Un bannissement vu par l'administrateur.
 *
 * @param leveeLe   null s'il n'a pas été levé avant sa fin
 * @param parAdmin  faux s'il a été décidé automatiquement
 * @param contestee vrai si une contestation attend une réponse
 */
public record Bannissement(
        UUID id, int rang, Instant debut, Instant fin, Instant leveeLe, boolean parAdmin, boolean contestee) {
}
