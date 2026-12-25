package sn.wotei.video.rencontre.domain.exception;

import sn.wotei.video.shared.domain.exception.BusinessRuleException;

public class PaysFermeException extends BusinessRuleException {

    public PaysFermeException() {
        super("PAYS_FERME", "Ce pays n'est pas encore ouvert.");
    }
}
