package sn.jokko.acces.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class InvitationImposeeException extends ConflictException {

    public InvitationImposeeException() {
        super("INVITATION_IMPOSEE", "La configuration du serveur réserve le site aux personnes invitées.");
    }
}
