package sn.wotei.video.rencontre.domain.port.in;

import java.util.UUID;

/** Garde un visiteur en vie, et retente un appariement s'il attend. */
public interface MaintenirPresenceUseCase {

    void maintenir(UUID visiteurId);
}
