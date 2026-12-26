package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.BusinessRuleException;

public class SignalementTardifException extends BusinessRuleException {

    public SignalementTardifException() {
        super("SIGNALEMENT_TARDIF", "Cette rencontre est terminée depuis trop longtemps.");
    }
}
