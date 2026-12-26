package sn.jokko.moderation.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.jokko.moderation.domain.command.DeciderCommand;
import sn.jokko.moderation.domain.command.TraiterAlerteCommand;
import sn.jokko.moderation.domain.exception.DejaTraiteException;
import sn.jokko.moderation.domain.exception.DossierInconnuException;
import sn.jokko.moderation.domain.model.AlerteDetail;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.port.out.DecisionRepository;
import sn.jokko.moderation.domain.port.out.DossierRepository;
import sn.jokko.shared.domain.port.out.JournalAdminPort;

/** Une décision, sa conséquence et sa trace au journal : tout est enregistré, ou rien. */
@Service
@RequiredArgsConstructor
public class EnregistrementDecision {

    private final DossierRepository dossiers;
    private final DecisionRepository decisions;
    private final SanctionAutomatique sanctions;
    private final JournalAdminPort journal;
    private final Clock clock;

    /** Rend la sanction prononcée, si l'administrateur en a voulu une et que la personne n'était pas déjà suspendue. */
    @Transactional
    public Optional<Sanction> traiter(TraiterAlerteCommand command) {
        Instant date = clock.instant();
        AlerteDetail alerte = dossiers.alerte(command.alerteId(), date).orElseThrow(DossierInconnuException::new);
        if (!decisions.traiter(command, date)) {
            throw new DejaTraiteException();
        }
        journal.journaliser(
                command.suspendre() ? "ALERTE_TRAITEE_SUSPENSION" : "ALERTE_TRAITEE", command.alerteId(), date);
        return command.suspendre()
                ? sanctions.suspendreGravement(alerte.dossier().cibleId(), command.note(), date)
                : Optional.empty();
    }

    @Transactional
    public void decider(DeciderCommand command) {
        Instant date = clock.instant();
        dossiers.contestation(command.contestationId()).orElseThrow(DossierInconnuException::new);
        if (!decisions.decider(command, date)) {
            throw new DejaTraiteException();
        }
        journal.journaliser("CONTESTATION_" + command.decision(), command.contestationId(), date);
    }
}
