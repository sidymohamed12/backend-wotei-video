package sn.jokko.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Un signalement à annoncer à l'administrateur, sans le contenu du chat.
 *
 * @param automatique  vrai si la détection de nudité a signalé toute seule
 * @param recus        nombre total de signalements contre cette personne ou son adresse IP
 * @param banniJusqua  fin de son bannissement, ou null si elle n'est pas bannie
 */
public record SignalementRecu(
        UUID id, Motif motif, boolean automatique, Instant creeLe, long recus, Instant banniJusqua) {
}
