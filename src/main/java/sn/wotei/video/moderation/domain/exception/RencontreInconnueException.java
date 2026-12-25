package sn.wotei.video.moderation.domain.exception;

import sn.wotei.video.shared.domain.exception.NotFoundException;

public class RencontreInconnueException extends NotFoundException {

    public RencontreInconnueException() {
        super("RENCONTRE_INCONNUE", "Vous n'avez pas participé à cette rencontre.");
    }
}
