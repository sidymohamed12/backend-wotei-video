package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class DejaTraiteException extends ConflictException {

    public DejaTraiteException() {
        super("DEJA_TRAITE", "Ce dossier est déjà traité.");
    }
}
