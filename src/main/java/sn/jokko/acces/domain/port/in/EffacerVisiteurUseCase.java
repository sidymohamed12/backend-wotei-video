package sn.jokko.acces.domain.port.in;

import java.util.UUID;

public interface EffacerVisiteurUseCase {

    /** Rejouable : un visiteur déjà effacé, ou inconnu, ne pose pas de problème. */
    void effacer(UUID visiteurId);
}
