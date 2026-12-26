package sn.jokko.moderation.domain.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.model.SanctionEnCours;

/** Une sanction vaut pour le visiteur et pour son adresse IP : effacer ses cookies ne la lève pas. */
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
