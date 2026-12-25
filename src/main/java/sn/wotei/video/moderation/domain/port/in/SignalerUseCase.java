package sn.wotei.video.moderation.domain.port.in;

import sn.wotei.video.moderation.domain.command.SignalerCommand;
import sn.wotei.video.moderation.domain.model.Signalement;

public interface SignalerUseCase {

    /** Rejouable : un second signalement de la même rencontre rend le premier. */
    Signalement signaler(SignalerCommand command);
}
