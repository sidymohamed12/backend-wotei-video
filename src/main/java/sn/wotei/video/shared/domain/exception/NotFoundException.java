package sn.wotei.video.shared.domain.exception;

/** Ressource introuvable. */
public abstract class NotFoundException extends DomainException {

    protected NotFoundException(String code, String message) {
        super(code, message);
    }
}
