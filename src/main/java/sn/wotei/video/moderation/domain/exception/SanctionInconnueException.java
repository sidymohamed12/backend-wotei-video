package sn.wotei.video.moderation.domain.exception;

import sn.wotei.video.shared.domain.exception.NotFoundException;

public class SanctionInconnueException extends NotFoundException {

    public SanctionInconnueException() {
        super("SANCTION_INCONNUE", "Aucune suspension en cours avec cet identifiant.");
    }
}
