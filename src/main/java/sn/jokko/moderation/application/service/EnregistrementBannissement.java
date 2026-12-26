package sn.jokko.moderation.application.service;

import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.jokko.moderation.domain.command.BannirCommand;
import sn.jokko.moderation.domain.command.LeverCommand;
import sn.jokko.moderation.domain.exception.BannissementTermineException;
import sn.jokko.moderation.domain.exception.DejaBanniException;
import sn.jokko.moderation.domain.exception.DossierInconnuException;
import sn.jokko.moderation.domain.model.Dossier;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.port.out.BannissementRepository;
import sn.jokko.moderation.domain.port.out.DossierRepository;
import sn.jokko.shared.domain.port.out.JournalAdminPort;

/** La décision et sa trace au journal : tout est enregistré, ou rien. */
@Service
@RequiredArgsConstructor
public class EnregistrementBannissement {

    private final DossierRepository dossiers;
    private final BannissementRepository bannissements;
    private final SanctionAutomatique sanctions;
    private final JournalAdminPort journal;
    private final Clock clock;

    @Transactional
    public Sanction bannir(BannirCommand command) {
        Instant date = clock.instant();
        Dossier dossier = dossiers.signalement(command.signalementId(), date)
                .orElseThrow(DossierInconnuException::new).dossier();
        Sanction sanction = sanctions.suspendre(dossier.cibleId(), command.duree(), command.note(), date)
                .orElseThrow(DejaBanniException::new);
        journal.journaliser("BANNISSEMENT_PRONONCE", sanction.id(), date);
        return sanction;
    }

    @Transactional
    public void lever(LeverCommand command) {
        Instant date = clock.instant();
        bannissements.trouver(command.bannissementId()).orElseThrow(DossierInconnuException::new);
        if (!bannissements.lever(command, date)) {
            throw new BannissementTermineException();
        }
        journal.journaliser("BANNISSEMENT_LEVE", command.bannissementId(), date);
    }
}
