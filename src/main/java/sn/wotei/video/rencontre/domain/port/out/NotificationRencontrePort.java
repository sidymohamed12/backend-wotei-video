package sn.wotei.video.rencontre.domain.port.out;

import java.util.UUID;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonAnnoncee;

public interface NotificationRencontrePort {

    void enAttente(UUID visiteurId);

    /** Rend faux si le visiteur n'est plus connecté. */
    boolean appariementTrouve(Participation participation);

    void rencontreTerminee(UUID visiteurId, UUID rencontreId, RaisonAnnoncee raison);
}
