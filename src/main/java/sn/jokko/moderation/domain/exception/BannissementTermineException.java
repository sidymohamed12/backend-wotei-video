package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class BannissementTermineException extends ConflictException {

    public BannissementTermineException() {
        super("BANNISSEMENT_TERMINE", "Ce bannissement est déjà terminé ou levé.");
    }
}
