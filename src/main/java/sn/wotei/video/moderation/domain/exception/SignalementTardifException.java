package sn.wotei.video.moderation.domain.exception;

import sn.wotei.video.shared.domain.exception.BusinessRuleException;

public class SignalementTardifException extends BusinessRuleException {

    public SignalementTardifException() {
        super("SIGNALEMENT_TARDIF", "Cette rencontre est terminée depuis trop longtemps.");
    }
}
