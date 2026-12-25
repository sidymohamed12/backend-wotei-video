package sn.wotei.video.acces.domain.port.out;

import java.util.Optional;
import java.util.UUID;
import sn.wotei.video.acces.domain.model.Visiteur;

public interface VisiteurRepository {

    Optional<Visiteur> trouver(UUID visiteurId);

    /** Crée ou met à jour. */
    void enregistrer(Visiteur visiteur);
}
