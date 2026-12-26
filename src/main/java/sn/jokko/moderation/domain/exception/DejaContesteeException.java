package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class DejaContesteeException extends ConflictException {

    public DejaContesteeException() {
        super("DEJA_CONTESTEE", "Cette suspension a déjà été contestée.");
    }
}
