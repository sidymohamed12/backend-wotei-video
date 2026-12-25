package sn.wotei.video.moderation.domain.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import sn.wotei.video.moderation.domain.model.Sanction;
import sn.wotei.video.moderation.domain.model.SanctionEnCours;

public interface SanctionRepository {

    /** Jusqu'à la fin de la transaction, une seule décision à la fois pour ce visiteur. */
    void verrouiller(UUID visiteurId);

    Optional<SanctionEnCours> enCours(UUID visiteurId, Instant date);

    Optional<Instant> debutDerniere(UUID visiteurId);

    /** Sans les sanctions levées. */
    long compterDepuis(UUID visiteurId, Instant depuis);

    void enregistrer(Sanction sanction);

    /** Rend faux si la sanction est déjà contestée. */
    boolean contester(UUID sanctionId, String texte, Instant date);
}
