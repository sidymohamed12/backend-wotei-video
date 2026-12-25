package sn.wotei.video.moderation.application.usecase;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.moderation.domain.command.ContesterCommand;
import sn.wotei.video.moderation.domain.exception.DejaContesteeException;
import sn.wotei.video.moderation.domain.exception.SanctionInconnueException;
import sn.wotei.video.moderation.domain.model.SanctionEnCours;
import sn.wotei.video.moderation.domain.port.in.SanctionPersonnelleUseCase;
import sn.wotei.video.moderation.domain.port.out.SanctionRepository;

@Service
@RequiredArgsConstructor
public class SanctionPersonnelleUseCaseImpl implements SanctionPersonnelleUseCase {

    private final SanctionRepository sanctions;
    private final Clock clock;

    @Override
    public Optional<SanctionEnCours> consulter(UUID visiteurId) {
        return sanctions.enCours(visiteurId, clock.instant());
    }

    /** La sanction d'un autre visiteur est « inconnue » : rien ne révèle qu'elle existe. */
    @Override
    public void contester(ContesterCommand command) {
        consulter(command.visiteurId())
                .filter(enCours -> enCours.sanction().id().equals(command.sanctionId()))
                .orElseThrow(SanctionInconnueException::new);
        boolean nouvelle = sanctions.contester(command.sanctionId(), command.texte(), clock.instant());
        if (!nouvelle) {
            throw new DejaContesteeException();
        }
    }
}
