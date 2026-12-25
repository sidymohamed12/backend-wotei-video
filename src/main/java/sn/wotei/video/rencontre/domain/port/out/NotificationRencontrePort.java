package sn.wotei.video.rencontre.domain.port.out;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonAnnoncee;

public interface NotificationRencontrePort {

    void enAttente(UUID visiteurId);

    /** Rend faux si le visiteur n'est plus connecté. */
    boolean appariementTrouve(Participation participation);

    /** Prévient que l'autre personne a perdu sa connexion et peut revenir pendant ce délai. */
    void pairInstable(Participation participation, Duration delai);

    /** {@code pairPresent} faux : l'autre personne est attendue, son retour sera annoncé. */
    void repriseAcceptee(Participation participation, boolean pairPresent);

    /** Prévient que l'autre personne est revenue. Rend faux si le destinataire n'est plus connecté. */
    boolean pairRevenu(Participation participation);

    /** Annonce la suspension, puis ferme la connexion. */
    void suspendre(UUID visiteurId, Instant fin);

    void rencontreTerminee(UUID visiteurId, UUID rencontreId, RaisonAnnoncee raison);
}
