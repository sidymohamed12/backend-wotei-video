package sn.wotei.video.acces.domain.exception;

import sn.wotei.video.shared.domain.exception.ForbiddenException;

public class InvitationInvalideException extends ForbiddenException {

    public InvitationInvalideException() {
        super("INVITATION_INVALIDE", "Ce code d'invitation n'est pas valable.");
    }
}
