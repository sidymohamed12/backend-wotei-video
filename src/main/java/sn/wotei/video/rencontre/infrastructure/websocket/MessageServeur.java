package sn.wotei.video.rencontre.infrastructure.websocket;

import java.util.Map;
import java.util.UUID;

/** Message envoyé à un navigateur, dans la même enveloppe que les messages reçus. */
public record MessageServeur(int v, String type, String id, UUID rencontreId, Object data) {

    public static MessageServeur de(String type, UUID rencontreId, Object data) {
        return new MessageServeur(MessageClient.VERSION, type, null, rencontreId, data);
    }

    public static MessageServeur erreur(UUID rencontreId, String code, String message) {
        return de("erreur", rencontreId, Map.of("code", code, "message", message));
    }
}
