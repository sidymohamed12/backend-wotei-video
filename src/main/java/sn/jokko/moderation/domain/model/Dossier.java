package sn.jokko.moderation.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Un signalement et sa preuve, pour l'administrateur seulement.
 *
 * @param noteImage note de nudité si une image a déclenché ou confirmé le signalement, sinon null
 */
public record Dossier(
        UUID signalementId,
        Motif motif,
        boolean auteurFiable,
        Double noteImage,
        Instant creeLe,
        UUID cibleId,
        List<Message> messages) {

    public Dossier {
        messages = List.copyOf(messages);
    }

    /** @param deLaCible vrai si la personne signalée a écrit ce message */
    public record Message(boolean deLaCible, String texte, Instant envoyeLe) {
    }
}
