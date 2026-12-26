package sn.jokko.moderation.domain.port.in;

import java.util.UUID;
import sn.jokko.moderation.domain.command.BannirCommand;
import sn.jokko.moderation.domain.command.LeverCommand;

/** Bannir ou débannir à la main. */
public interface GererBannissementUseCase {

    /** Rend l'identifiant du bannissement. */
    UUID bannir(BannirCommand command);

    /** Lève tous les bannissements en cours de la personne, et répond à sa contestation. */
    void lever(LeverCommand command);
}
