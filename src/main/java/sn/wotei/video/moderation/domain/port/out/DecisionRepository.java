package sn.wotei.video.moderation.domain.port.out;

import java.time.Instant;
import java.util.UUID;
import sn.wotei.video.moderation.domain.command.DeciderCommand;
import sn.wotei.video.moderation.domain.command.TraiterAlerteCommand;
import sn.wotei.video.moderation.domain.model.ANotifier;

/** Écritures de l'administrateur. */
public interface DecisionRepository {

    /** Rend faux si l'alerte est déjà traitée. */
    boolean traiter(TraiterAlerteCommand command, Instant date);

    /** Rend faux si la contestation est déjà décidée. Une annulation lève aussi la sanction. */
    boolean decider(DeciderCommand command, Instant date);

    void journaliser(String action, UUID cibleId, Instant date);

    void marquerNotifies(ANotifier nouveautes, Instant date);
}
