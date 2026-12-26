package sn.jokko.rencontre.domain.port.in;

import java.util.UUID;
import sn.jokko.rencontre.domain.model.RaisonFin;

public interface TerminerRencontreUseCase {

    void terminer(UUID visiteurId, UUID rencontreId, RaisonFin raison);
}
