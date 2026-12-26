package sn.jokko.moderation.domain.service;

import java.time.Duration;

/**
 * Réglages des bannissements (ADR 0016).
 *
 * @param delaiSignalement  temps pour signaler après la fin de la rencontre
 * @param seuilSignalements nombre de machines différentes dont les signalements déclenchent un bannissement
 * @param fenetre           période pendant laquelle ces signalements s'additionnent
 * @param memoire           période pendant laquelle un bannissement passé compte dans le rang du suivant
 * @param dureeBannissement durée d'un bannissement automatique
 * @param dureeGrave        durée d'une suspension décidée par l'administrateur sur une alerte grave
 */
public record ReglesModeration(
        Duration delaiSignalement,
        int seuilSignalements,
        Duration fenetre,
        Duration memoire,
        Duration dureeBannissement,
        Duration dureeGrave) {

    public ReglesModeration {
        if (seuilSignalements < 1 || !dureeBannissement.isPositive() || !dureeGrave.isPositive()
                || !fenetre.isPositive()) {
            throw new IllegalArgumentException("Il faut au moins un signalement et des durées positives");
        }
    }
}
