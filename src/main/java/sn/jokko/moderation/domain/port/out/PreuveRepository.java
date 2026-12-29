package sn.jokko.moderation.domain.port.out;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import sn.jokko.moderation.domain.command.ReexaminerCommand;
import sn.jokko.moderation.domain.model.PreuveGelee;
import sn.jokko.shared.domain.model.Tranche;

public interface PreuveRepository {

    /** La plus proche de son échéance d'abord. */
    Tranche<PreuveGelee> lister(int page, Duration conservation);

    /** Échéances des preuves gelées dont la dernière décision précède cette date, la plus proche d'abord. */
    List<Instant> echeances(Instant decideesAvant, Duration conservation);

    /** Rend faux si la preuve n'est plus gelée, ou si son alerte n'est pas traitée. */
    boolean reexaminer(ReexaminerCommand command, Instant date);
}
