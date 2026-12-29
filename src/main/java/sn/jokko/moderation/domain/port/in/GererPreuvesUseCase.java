package sn.jokko.moderation.domain.port.in;

import sn.jokko.moderation.domain.command.ReexaminerCommand;
import sn.jokko.moderation.domain.model.PreuveGelee;
import sn.jokko.shared.domain.model.Tranche;

/** Preuves gelées : aucune ne reste plus de 2 ans sans nouvelle décision (ADR 0008). */
public interface GererPreuvesUseCase {

    Tranche<PreuveGelee> lister(int page);

    void reexaminer(ReexaminerCommand command);

    /** Écrit à l'administrateur s'il reste des preuves à réexaminer. */
    void rappeler();
}
