package sn.jokko.shared.domain.port.out;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import sn.jokko.shared.domain.model.ActiviteVisiteur;
import sn.jokko.shared.domain.model.RencontrePassee;

/** Ce que les autres features peuvent savoir et demander des rencontres. */
public interface RencontresPort {

    /** Vide si ce visiteur n'a pas participé à cette rencontre. */
    Optional<RencontrePassee> trouver(UUID rencontreId, UUID participantId);

    ActiviteVisiteur activite(UUID visiteurId, Duration dureeLongue, Instant recenteDepuis);

    /** Vrai s'il est en rencontre, ou si l'une d'elles s'est terminée après cette date. */
    boolean enRencontreDepuis(UUID visiteurId, Instant date);
}
