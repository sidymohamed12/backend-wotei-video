package sn.wotei.video.shared.domain.exception;

/** L'opération entre en conflit avec l'état actuel. */
public abstract class ConflictException extends DomainException {

    protected ConflictException(String code, String message) {
        super(code, message);
    }
}
