package sn.wotei.video.moderation.application.usecase;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.moderation.domain.exception.DossierInconnuException;
import sn.wotei.video.moderation.domain.model.AlerteDetail;
import sn.wotei.video.moderation.domain.model.AlerteResume;
import sn.wotei.video.moderation.domain.model.ContestationDetail;
import sn.wotei.video.moderation.domain.model.ContestationResume;
import sn.wotei.video.moderation.domain.port.in.ConsulterDossiersUseCase;
import sn.wotei.video.moderation.domain.port.out.DecisionRepository;
import sn.wotei.video.moderation.domain.port.out.DossierRepository;

@Service
@RequiredArgsConstructor
public class ConsulterDossiersUseCaseImpl implements ConsulterDossiersUseCase {

    private final DossierRepository dossiers;
    private final DecisionRepository journal;
    private final Clock clock;

    @Override
    public List<AlerteResume> alertes(boolean traitees) {
        return dossiers.alertes(traitees);
    }

    @Override
    public AlerteDetail alerte(UUID id) {
        AlerteDetail alerte = dossiers.alerte(id, clock.instant()).orElseThrow(DossierInconnuException::new);
        journal.journaliser("ALERTE_LUE", id, clock.instant());
        return alerte;
    }

    @Override
    public List<ContestationResume> contestationsOuvertes() {
        return dossiers.contestationsOuvertes();
    }

    @Override
    public ContestationDetail contestation(UUID id) {
        ContestationDetail contestation = dossiers.contestation(id).orElseThrow(DossierInconnuException::new);
        journal.journaliser("CONTESTATION_LUE", id, clock.instant());
        return contestation;
    }
}
