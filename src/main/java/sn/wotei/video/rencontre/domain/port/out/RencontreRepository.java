package sn.wotei.video.rencontre.domain.port.out;

import java.time.Instant;
import java.util.UUID;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonFin;

public interface RencontreRepository {

    void enregistrer(Participation initiateur, Instant demarreeLe);

    /** Rend vrai pour le seul appel qui termine réellement la rencontre. */
    boolean terminer(UUID rencontreId, RaisonFin raison, Instant termineeLe);
}
