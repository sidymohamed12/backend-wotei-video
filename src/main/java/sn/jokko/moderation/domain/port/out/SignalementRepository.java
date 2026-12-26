package sn.jokko.moderation.domain.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import sn.jokko.moderation.domain.model.Signalement;
import sn.jokko.shared.domain.model.MessageChat;

public interface SignalementRepository {

    Optional<Signalement> trouver(UUID rencontreId, UUID auteurId);

    /** Rend faux si cet auteur a déjà signalé cette rencontre. */
    boolean enregistrer(Signalement signalement, List<MessageChat> messages);

    long compterDe(UUID auteurId, Instant depuis);

    /** Nombre de personnes fiables différentes qui ont signalé ce visiteur après cette date. */
    long compterRapporteursFiables(UUID cibleId, Instant apres);
}
