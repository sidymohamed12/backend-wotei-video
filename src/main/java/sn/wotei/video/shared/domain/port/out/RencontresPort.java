package sn.wotei.video.shared.domain.port.out;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import sn.wotei.video.shared.domain.model.ActiviteVisiteur;
import sn.wotei.video.shared.domain.model.RencontrePassee;

/** Ce que les autres features peuvent savoir et demander des rencontres. */
public interface RencontresPort {

    /** Vide si ce visiteur n'a pas participé à cette rencontre. */
    Optional<RencontrePassee> trouver(UUID rencontreId, UUID participantId);

    ActiviteVisiteur activite(UUID visiteurId, Duration dureeLongue, Instant recenteDepuis);

    /** Ces deux visiteurs ne se rencontreront plus. Rejouable. */
    void bloquer(UUID visiteurA, UUID visiteurB, Instant date);
}
