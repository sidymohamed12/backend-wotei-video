package sn.jokko.rencontre.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class RencontreInactiveException extends ConflictException {

    public RencontreInactiveException() {
        super("RENCONTRE_INACTIVE", "Cette rencontre n'est pas en cours.");
    }
}
