package sn.jokko.moderation.domain.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import sn.jokko.moderation.domain.model.ANotifier;
import sn.jokko.moderation.domain.model.AlerteDetail;
import sn.jokko.moderation.domain.model.AlerteResume;
import sn.jokko.moderation.domain.model.ContestationDetail;
import sn.jokko.moderation.domain.model.ContestationResume;
import sn.jokko.moderation.domain.model.Dossier;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.SignalementResume;
import sn.jokko.shared.domain.model.Tranche;

/** Lectures de l'administrateur. */
public interface DossierRepository {

    List<AlerteResume> alertes(boolean traitees);

    Optional<AlerteDetail> alerte(UUID id, Instant date);

    /** Comme {@link #alerte}, pour n'importe quel motif. */
    Optional<AlerteDetail> signalement(UUID id, Instant date);

    /** @param motif null pour tous les motifs */
    Tranche<SignalementResume> signalements(Motif motif, int page, Instant date);

    List<ContestationResume> contestations(boolean ouvertes);

    Optional<ContestationDetail> contestation(UUID id);

    /** Signalements reçus dans la période qui a mené à la sanction, contre la personne ou son adresse IP. */
    List<Dossier> dossiersContre(UUID sanctionId);

    ANotifier aNotifier(Instant date);
}
