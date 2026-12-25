package sn.wotei.video.shared.domain.exception;

/** L'opération n'est pas permise à cet appelant. */
public abstract class ForbiddenException extends DomainException {

    protected ForbiddenException(String code, String message) {
        super(code, message);
    }
}
