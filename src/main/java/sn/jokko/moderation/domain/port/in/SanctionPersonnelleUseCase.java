package sn.jokko.moderation.domain.port.in;

import java.util.Optional;
import java.util.UUID;
import sn.jokko.moderation.domain.command.ContesterCommand;
import sn.jokko.moderation.domain.model.SanctionEnCours;

/** Ce qu'un visiteur suspendu peut voir et faire. */
public interface SanctionPersonnelleUseCase {

    Optional<SanctionEnCours> consulter(UUID visiteurId);

    void contester(ContesterCommand command);
}
