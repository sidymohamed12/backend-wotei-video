package sn.jokko.acces.domain.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import sn.jokko.acces.domain.model.Visiteur;

public interface VisiteurRepository {

    Optional<Visiteur> trouver(UUID visiteurId);

    /** Crée ou met à jour. */
    void enregistrer(Visiteur visiteur);

    /** Retient que ce visiteur est encore actif, une fois par jour au plus. */
    void marquerVisite(UUID visiteurId, Instant date);

    /** Sans effet s'il n'existe plus. */
    void supprimer(UUID visiteurId);
}
