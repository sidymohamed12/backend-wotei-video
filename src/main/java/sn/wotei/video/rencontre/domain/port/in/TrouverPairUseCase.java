package sn.wotei.video.rencontre.domain.port.in;

import java.util.UUID;

/** Autorise un échange : seul un participant de la rencontre en cours obtient son pair. */
public interface TrouverPairUseCase {

    UUID pairDe(UUID visiteurId, UUID rencontreId);
}
