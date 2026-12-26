package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class DejaBanniException extends ConflictException {

    public DejaBanniException() {
        super("DEJA_BANNI", "Cette personne est déjà bannie au moins aussi longtemps.");
    }
}
