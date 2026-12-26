package sn.jokko.administration.application.usecase;

import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.administration.domain.model.LigneJournal;
import sn.jokko.administration.domain.model.Statistiques;
import sn.jokko.administration.domain.port.in.ConsulterActiviteUseCase;
import sn.jokko.administration.domain.port.out.JournalRepository;
import sn.jokko.administration.domain.port.out.StatistiquesRepository;
import sn.jokko.shared.domain.model.Tranche;

@Service
@RequiredArgsConstructor
public class ConsulterActiviteUseCaseImpl implements ConsulterActiviteUseCase {

    private final StatistiquesRepository statistiques;
    private final JournalRepository journal;
    private final Clock clock;

    @Override
    public Statistiques statistiques(int jours) {
        return statistiques.calculer(LocalDate.now(clock).minusDays(jours - 1L), clock.instant());
    }

    @Override
    public Tranche<LigneJournal> journal(int page) {
        return journal.lister(page);
    }
}
