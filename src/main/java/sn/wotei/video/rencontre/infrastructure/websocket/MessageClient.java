package sn.wotei.video.rencontre.infrastructure.websocket;

import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Message reçu d'un navigateur (protocole v1, §4.2 du plan). */
public record MessageClient(int v, String type, String id, UUID rencontreId, JsonNode data) {

    public static final int VERSION = 1;

    public String texte(String champ) {
        return data == null ? "" : data.path(champ).asString("");
    }
}
