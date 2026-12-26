package sn.jokko.acces.domain.exception;

import sn.jokko.shared.domain.exception.NotFoundException;

public class InvitationInconnueException extends NotFoundException {

    public InvitationInconnueException() {
        super("INVITATION_INCONNUE", "Ce code d'invitation n'existe pas.");
    }
}
