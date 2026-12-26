package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.TooManyRequestsException;

public class TropDImagesException extends TooManyRequestsException {

    public TropDImagesException() {
        super("TROP_D_IMAGES", "Trop d'images envoyées, réessayez dans une minute.");
    }
}
