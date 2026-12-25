package sn.wotei.video.moderation.domain.service;

import java.time.Duration;
import java.util.List;

/**
 * Réglages des sanctions automatiques (ADR 0007).
 *
 * @param delaiSignalement temps pour signaler après la fin de la rencontre
 * @param seuilRapporteurs nombre de personnes fiables différentes qui déclenche une sanction
 * @param fenetre          période pendant laquelle leurs signalements s'additionnent
 * @param memoire          période pendant laquelle une sanction passée alourdit la suivante
 * @param durees           durée de la 1re sanction, de la 2e, puis des suivantes
 */
public record ReglesModeration(
        Duration delaiSignalement, int seuilRapporteurs, Duration fenetre, Duration memoire, List<Duration> durees) {

    public ReglesModeration {
        durees = List.copyOf(durees);
        if (durees.isEmpty() || seuilRapporteurs < 1) {
            throw new IllegalArgumentException("Il faut au moins une durée et un rapporteur");
        }
    }
}
