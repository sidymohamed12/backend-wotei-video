package sn.wotei.video.shared.domain.exception;

/** Une règle métier interdit l'opération. */
public abstract class BusinessRuleException extends DomainException {

    protected BusinessRuleException(String code, String message) {
        super(code, message);
    }
}
