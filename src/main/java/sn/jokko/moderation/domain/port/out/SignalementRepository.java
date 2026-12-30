package sn.jokko.moderation.domain.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import sn.jokko.moderation.domain.model.Signalement;
import sn.jokko.moderation.domain.model.Temoins;
import sn.jokko.shared.domain.model.MessageChat;

public interface SignalementRepository {

    Optional<Signalement> trouver(UUID rencontreId, UUID auteurId);

    /** Rend faux si cet auteur a déjà signalé cette rencontre. */
    boolean enregistrer(Signalement signalement, List<MessageChat> messages);

    /** Garde la note la plus haute. Rend faux si le signalement en avait déjà une au moins aussi haute. */
    boolean releverNote(UUID signalementId, double note);

    long compterDe(UUID auteurId, Instant depuis);

    /** Machines différentes d'où ce visiteur, ou son adresse IP, a été signalé après cette date. */
    Temoins compterTemoins(UUID cibleId, Instant apres);
}
