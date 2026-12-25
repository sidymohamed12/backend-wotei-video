package sn.wotei.video.moderation.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Un signalement et sa preuve, pour l'administrateur seulement. */
public record Dossier(
        UUID signalementId, Motif motif, boolean auteurFiable, Instant creeLe, UUID cibleId, List<Message> messages) {

    public Dossier {
        messages = List.copyOf(messages);
    }

    /** @param deLaCible vrai si la personne signalée a écrit ce message */
    public record Message(boolean deLaCible, String texte, Instant envoyeLe) {
    }
}
