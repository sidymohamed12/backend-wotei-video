package sn.wotei.video.acces.domain.exception;

import sn.wotei.video.shared.domain.exception.ForbiddenException;

public class VerificationRefuseeException extends ForbiddenException {

    public VerificationRefuseeException() {
        super("VERIFICATION_REFUSEE", "La vérification anti-robot a échoué, réessayez.");
    }
}
