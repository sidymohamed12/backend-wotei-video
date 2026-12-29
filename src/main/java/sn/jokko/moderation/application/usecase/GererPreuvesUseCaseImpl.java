package sn.jokko.moderation.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.jokko.moderation.domain.command.ReexaminerCommand;
import sn.jokko.moderation.domain.exception.AlerteATraiterException;
import sn.jokko.moderation.domain.exception.DejaTraiteException;
import sn.jokko.moderation.domain.exception.DossierInconnuException;
import sn.jokko.moderation.domain.model.AlerteDetail;
import sn.jokko.moderation.domain.model.PreuveGelee;
import sn.jokko.moderation.domain.port.in.GererPreuvesUseCase;
import sn.jokko.moderation.domain.port.out.DossierRepository;
import sn.jokko.moderation.domain.port.out.PreuveRepository;
import sn.jokko.moderation.domain.service.ReglesPreuves;
import sn.jokko.shared.domain.model.Tranche;
import sn.jokko.shared.domain.port.out.JournalAdminPort;
import sn.jokko.shared.domain.port.out.MessageAdminPort;

@Service
@RequiredArgsConstructor
public class GererPreuvesUseCaseImpl implements GererPreuvesUseCase {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRENCH);

    private final PreuveRepository preuves;
    private final DossierRepository dossiers;
    private final JournalAdminPort journal;
    private final MessageAdminPort messages;
    private final ReglesPreuves regles;
    private final Clock clock;

    @Override
    public Tranche<PreuveGelee> lister(int page) {
        return preuves.lister(page, regles.conservation());
    }

    /** La décision et sa trace au journal : tout est enregistré, ou rien. */
    @Override
    @Transactional
    public void reexaminer(ReexaminerCommand command) {
        Instant date = clock.instant();
        AlerteDetail alerte =
                dossiers.alerte(command.preuveId(), date).orElseThrow(DossierInconnuException::new);
        if (!alerte.traitee()) {
            throw new AlerteATraiterException();
        }
        if (!preuves.reexaminer(command, date)) {
            throw new DejaTraiteException();
        }
        journal.journaliser(command.conserver() ? "PREUVE_GARDEE" : "PREUVE_LIBEREE", command.preuveId(), date);
    }

    /** Sans trace d'envoi : le rappel revient à chaque passage, jusqu'à la décision. */
    @Override
    public void rappeler() {
        List<Instant> echeances =
                preuves.echeances(regles.limiteRappel(clock.instant()), regles.conservation());
        if (echeances.isEmpty()) {
            return;
        }
        messages.envoyerAlerte("""
                Preuves gelées à réexaminer : %d
                Première échéance : %s. Garder ou libérer chaque preuve sur la page d'administration."""
                .formatted(echeances.size(), DATE.format(echeances.getFirst().atZone(clock.getZone()))));
    }
}
