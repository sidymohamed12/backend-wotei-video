package sn.wotei.video.rencontre.domain.port.in;

import java.util.UUID;
import sn.wotei.video.rencontre.domain.model.RaisonFin;

public interface TerminerRencontreUseCase {

    void terminer(UUID visiteurId, UUID rencontreId, RaisonFin raison);
}
