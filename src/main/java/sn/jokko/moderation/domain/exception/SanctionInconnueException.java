package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.NotFoundException;

public class SanctionInconnueException extends NotFoundException {

    public SanctionInconnueException() {
        super("SANCTION_INCONNUE", "Aucune suspension en cours avec cet identifiant.");
    }
}
