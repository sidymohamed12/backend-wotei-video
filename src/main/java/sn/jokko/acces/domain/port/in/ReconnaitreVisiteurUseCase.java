package sn.jokko.acces.domain.port.in;

import java.util.Optional;
import java.util.UUID;
import sn.jokko.acces.domain.model.Visiteur;

public interface ReconnaitreVisiteurUseCase {

    /** Le visiteur, seulement s'il existe et a accepté les règles en vigueur. */
    Optional<Visiteur> reconnaitre(UUID visiteurId);
}
