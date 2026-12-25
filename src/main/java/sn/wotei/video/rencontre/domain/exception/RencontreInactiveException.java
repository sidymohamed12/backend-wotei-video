package sn.wotei.video.rencontre.domain.exception;

import sn.wotei.video.shared.domain.exception.ConflictException;

public class RencontreInactiveException extends ConflictException {

    public RencontreInactiveException() {
        super("RENCONTRE_INACTIVE", "Cette rencontre n'est pas en cours.");
    }
}
