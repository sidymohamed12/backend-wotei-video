package sn.jokko.acces.domain.exception;

import sn.jokko.shared.domain.exception.BusinessRuleException;

public class MajoriteRequiseException extends BusinessRuleException {

    public MajoriteRequiseException() {
        super("MAJORITE_REQUISE", "Le site est réservé aux personnes de 18 ans ou plus.");
    }
}
