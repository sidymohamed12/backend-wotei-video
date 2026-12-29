package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class AlerteATraiterException extends ConflictException {

    public AlerteATraiterException() {
        super("ALERTE_A_TRAITER", "Cette alerte doit d'abord être traitée.");
    }
}
