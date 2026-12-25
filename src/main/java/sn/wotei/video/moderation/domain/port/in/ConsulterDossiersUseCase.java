package sn.wotei.video.moderation.domain.port.in;

import java.util.List;
import java.util.UUID;
import sn.wotei.video.moderation.domain.model.AlerteDetail;
import sn.wotei.video.moderation.domain.model.AlerteResume;
import sn.wotei.video.moderation.domain.model.ContestationDetail;
import sn.wotei.video.moderation.domain.model.ContestationResume;

/** Lecture par l'administrateur. Ouvrir un dossier est inscrit au journal. */
public interface ConsulterDossiersUseCase {

    List<AlerteResume> alertes(boolean traitees);

    AlerteDetail alerte(UUID id);

    List<ContestationResume> contestationsOuvertes();

    ContestationDetail contestation(UUID id);
}
