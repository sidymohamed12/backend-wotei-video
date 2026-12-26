package sn.jokko.shared.domain.exception;

/** Un service dont on dépend ne répond pas. L'appelant peut réessayer. */
public class IndisponibleException extends DomainException {

    public IndisponibleException(String message) {
        super("SERVICE_INDISPONIBLE", message);
    }
}
