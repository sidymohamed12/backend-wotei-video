package sn.jokko.acces.domain.exception;

import sn.jokko.shared.domain.exception.BusinessRuleException;

public class ReglesPerimeesException extends BusinessRuleException {

    public ReglesPerimeesException() {
        super("REGLES_PERIMEES", "Les règles ont changé, relisez-les avant de continuer.");
    }
}
