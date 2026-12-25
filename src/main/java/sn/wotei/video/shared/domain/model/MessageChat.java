package sn.wotei.video.shared.domain.model;

import java.time.Instant;
import java.util.UUID;

/** Un message tel que le serveur l'a relayé : personne ne peut le falsifier après coup. */
public record MessageChat(UUID auteurId, String texte, Instant envoyeLe) {
}
