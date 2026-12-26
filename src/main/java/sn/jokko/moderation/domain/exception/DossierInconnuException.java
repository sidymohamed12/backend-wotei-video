package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.NotFoundException;

public class DossierInconnuException extends NotFoundException {

    public DossierInconnuException() {
        super("DOSSIER_INCONNU", "Ce dossier n'existe pas ou a été supprimé.");
    }
}
