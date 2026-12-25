package sn.wotei.video.rencontre.domain.port.in;

import java.util.UUID;

public interface QuitterUseCase {

    /** Sort de la file d'attente, sans effet sur une rencontre en cours. */
    void quitterFile(UUID visiteurId);

    /** Le visiteur est parti pour de bon : sort de la file et termine la rencontre en cours. */
    void deconnecter(UUID visiteurId);
}
