package sn.jokko.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Un signalement dans la liste de l'administrateur, sans le contenu du chat.
 *
 * @param automatique   vrai si une image de nudité a déclenché ou confirmé le signalement
 * @param recus         nombre total de signalements contre cette personne ou son adresse IP
 * @param cibleBannie   vrai si elle est bannie en ce moment
 */
public record SignalementResume(
        UUID id, Motif motif, boolean automatique, Instant creeLe, long recus, boolean cibleBannie) {
}
