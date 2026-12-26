package sn.jokko.moderation.application.usecase;

import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.moderation.domain.exception.DossierInconnuException;
import sn.jokko.moderation.domain.model.AlerteDetail;
import sn.jokko.moderation.domain.model.Bannissement;
import sn.jokko.moderation.domain.model.BannissementDetail;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.SignalementResume;
import sn.jokko.moderation.domain.port.in.ConsulterModerationUseCase;
import sn.jokko.moderation.domain.port.out.BannissementRepository;
import sn.jokko.moderation.domain.port.out.DossierRepository;
import sn.jokko.shared.domain.model.Tranche;
import sn.jokko.shared.domain.port.out.JournalAdminPort;

@Service
@RequiredArgsConstructor
public class ConsulterModerationUseCaseImpl implements ConsulterModerationUseCase {

    private final DossierRepository dossiers;
    private final BannissementRepository bannissements;
    private final JournalAdminPort journal;
    private final Clock clock;

    @Override
    public Tranche<SignalementResume> signalements(Motif motif, int page) {
        return dossiers.signalements(motif, page, clock.instant());
    }

    @Override
    public AlerteDetail signalement(UUID id) {
        AlerteDetail signalement = dossiers.signalement(id, clock.instant()).orElseThrow(DossierInconnuException::new);
        journal.journaliser("SIGNALEMENT_LU", id, clock.instant());
        return signalement;
    }

    @Override
    public Tranche<Bannissement> bannissements(boolean enCours, int page) {
        return bannissements.lister(enCours, page, clock.instant());
    }

    @Override
    public BannissementDetail bannissement(UUID id) {
        BannissementDetail bannissement = bannissements.trouver(id).orElseThrow(DossierInconnuException::new);
        journal.journaliser("BANNISSEMENT_LU", id, clock.instant());
        return bannissement;
    }
}
