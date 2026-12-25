package sn.wotei.video.shared.domain.exception;

/** Racine des erreurs métier. Le code est stable et peut être lu par le front. */
public abstract class DomainException extends RuntimeException {

    private final String code;

    protected DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
