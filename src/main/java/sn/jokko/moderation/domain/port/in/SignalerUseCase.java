package sn.jokko.moderation.domain.port.in;

import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.model.Signalement;

public interface SignalerUseCase {

    /** Rejouable : un second signalement de la même rencontre rend le premier. Une image peut le confirmer. */
    Signalement signaler(SignalerCommand command);
}
