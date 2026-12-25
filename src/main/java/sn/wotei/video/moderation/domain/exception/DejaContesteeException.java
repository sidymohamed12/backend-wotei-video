package sn.wotei.video.moderation.domain.exception;

import sn.wotei.video.shared.domain.exception.ConflictException;

public class DejaContesteeException extends ConflictException {

    public DejaContesteeException() {
        super("DEJA_CONTESTEE", "Cette suspension a déjà été contestée.");
    }
}
