package sn.wotei.video.moderation.domain.exception;

import sn.wotei.video.shared.domain.exception.ConflictException;

public class DejaTraiteException extends ConflictException {

    public DejaTraiteException() {
        super("DEJA_TRAITE", "Ce dossier est déjà traité.");
    }
}
