package sn.jokko.administration.domain.port.in;

import sn.jokko.administration.domain.model.LigneJournal;
import sn.jokko.administration.domain.model.Statistiques;
import sn.jokko.shared.domain.model.Tranche;

/** Ce qui se passe sur le site, et ce que l'administrateur y a fait. */
public interface ConsulterActiviteUseCase {

    /** @param jours nombre de jours, aujourd'hui compris */
    Statistiques statistiques(int jours);

    Tranche<LigneJournal> journal(int page);
}
