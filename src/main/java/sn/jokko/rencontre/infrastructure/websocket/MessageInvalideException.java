package sn.jokko.rencontre.infrastructure.websocket;

import sn.jokko.shared.domain.exception.BusinessRuleException;

public class MessageInvalideException extends BusinessRuleException {

    public MessageInvalideException() {
        super("MESSAGE_INVALIDE", "Message non reconnu ou mal formé.");
    }
}
