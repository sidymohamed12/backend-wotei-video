package sn.jokko.moderation.domain.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import sn.jokko.moderation.domain.model.ANotifier;
import sn.jokko.moderation.domain.model.AlerteDetail;
import sn.jokko.moderation.domain.model.AlerteResume;
import sn.jokko.moderation.domain.model.ContestationDetail;
import sn.jokko.moderation.domain.model.ContestationResume;

/** Lectures de l'administrateur. */
public interface DossierRepository {

    List<AlerteResume> alertes(boolean traitees);

    Optional<AlerteDetail> alerte(UUID id, Instant date);

    List<ContestationResume> contestationsOuvertes();

    Optional<ContestationDetail> contestation(UUID id);

    ANotifier aNotifier(Instant date);
}
