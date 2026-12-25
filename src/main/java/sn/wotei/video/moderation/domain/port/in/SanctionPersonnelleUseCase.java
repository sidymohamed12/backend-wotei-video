package sn.wotei.video.moderation.domain.port.in;

import java.util.Optional;
import java.util.UUID;
import sn.wotei.video.moderation.domain.command.ContesterCommand;
import sn.wotei.video.moderation.domain.model.SanctionEnCours;

/** Ce qu'un visiteur suspendu peut voir et faire. */
public interface SanctionPersonnelleUseCase {

    Optional<SanctionEnCours> consulter(UUID visiteurId);

    void contester(ContesterCommand command);
}
