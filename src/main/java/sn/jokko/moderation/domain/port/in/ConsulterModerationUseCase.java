package sn.jokko.moderation.domain.port.in;

import java.util.UUID;
import sn.jokko.moderation.domain.model.AlerteDetail;
import sn.jokko.moderation.domain.model.Bannissement;
import sn.jokko.moderation.domain.model.BannissementDetail;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.SignalementResume;
import sn.jokko.shared.domain.model.Tranche;

/** Tous les signalements et bannissements, pour l'administrateur. Ouvrir un dossier est inscrit au journal. */
public interface ConsulterModerationUseCase {

    /** @param motif null pour tous les motifs */
    Tranche<SignalementResume> signalements(Motif motif, int page);

    AlerteDetail signalement(UUID id);

    Tranche<Bannissement> bannissements(boolean enCours, int page);

    BannissementDetail bannissement(UUID id);
}
