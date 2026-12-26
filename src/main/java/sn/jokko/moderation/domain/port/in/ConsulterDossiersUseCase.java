package sn.jokko.moderation.domain.port.in;

import java.util.List;
import java.util.UUID;
import sn.jokko.moderation.domain.model.AlerteDetail;
import sn.jokko.moderation.domain.model.AlerteResume;
import sn.jokko.moderation.domain.model.ContestationDetail;
import sn.jokko.moderation.domain.model.ContestationResume;

/** Lecture par l'administrateur. Ouvrir un dossier est inscrit au journal. */
public interface ConsulterDossiersUseCase {

    List<AlerteResume> alertes(boolean traitees);

    AlerteDetail alerte(UUID id);

    List<ContestationResume> contestations(boolean ouvertes);

    ContestationDetail contestation(UUID id);
}
