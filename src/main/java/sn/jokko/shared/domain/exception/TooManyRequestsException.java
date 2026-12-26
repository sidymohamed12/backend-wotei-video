package sn.jokko.shared.domain.exception;

/** Trop d'appels en peu de temps. */
public abstract class TooManyRequestsException extends DomainException {

    protected TooManyRequestsException(String code, String message) {
        super(code, message);
    }
}
