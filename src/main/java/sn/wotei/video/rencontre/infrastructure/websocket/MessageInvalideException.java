package sn.wotei.video.rencontre.infrastructure.websocket;

import sn.wotei.video.shared.domain.exception.BusinessRuleException;

public class MessageInvalideException extends BusinessRuleException {

    public MessageInvalideException() {
        super("MESSAGE_INVALIDE", "Message non reconnu ou mal formé.");
    }
}
