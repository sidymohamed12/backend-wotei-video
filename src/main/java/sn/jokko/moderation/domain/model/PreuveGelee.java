package sn.jokko.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Signalement que la suppression automatique ne touche pas.
 *
 * @param traitee   faux tant que l'alerte n'a reçu aucune décision
 * @param aRevoirLe date où il faut de nouveau décider de la garder
 */
public record PreuveGelee(UUID id, Motif motif, Instant creeLe, boolean traitee, Instant aRevoirLe) {
}
