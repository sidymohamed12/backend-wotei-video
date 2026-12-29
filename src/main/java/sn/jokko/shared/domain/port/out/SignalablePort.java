package sn.jokko.shared.domain.port.out;

import java.util.UUID;

public interface SignalablePort {

    /** Vrai si une personne rencontrée peut encore signaler ce visiteur. */
    boolean estSignalable(UUID visiteurId);
}
