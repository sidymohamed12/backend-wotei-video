package sn.wotei.video.shared.domain.exception;

public class PaysFermeException extends BusinessRuleException {

    public PaysFermeException() {
        super("PAYS_FERME", "Ce pays n'est pas encore ouvert.");
    }
}
