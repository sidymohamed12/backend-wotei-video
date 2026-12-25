package sn.wotei.video.rencontre.domain.port.out;

import java.time.Duration;
import java.util.UUID;

/** Délais de reprise en cours. */
public interface ReprisesPort {

    Duration delai();

    /** Lance le délai. Rend faux s'il court déjà : une nouvelle coupure ne le rallonge pas. */
    boolean ouvrir(UUID visiteurId, UUID rencontreId, Runnable siExpiree);

    boolean enCours(UUID visiteurId, UUID rencontreId);

    /** Arrête le délai. Rend vrai pour le seul appel qui l'arrête, avant son expiration. */
    boolean fermer(UUID visiteurId, UUID rencontreId);
}
