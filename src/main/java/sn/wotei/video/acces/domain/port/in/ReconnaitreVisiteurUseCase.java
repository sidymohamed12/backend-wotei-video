package sn.wotei.video.acces.domain.port.in;

import java.util.Optional;
import java.util.UUID;
import sn.wotei.video.acces.domain.model.Visiteur;

public interface ReconnaitreVisiteurUseCase {

    /** Le visiteur, seulement s'il existe et a accepté les règles en vigueur. */
    Optional<Visiteur> reconnaitre(UUID visiteurId);
}
