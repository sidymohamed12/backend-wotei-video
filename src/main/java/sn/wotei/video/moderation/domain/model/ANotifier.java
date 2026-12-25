package sn.wotei.video.moderation.domain.model;

import java.util.List;
import java.util.UUID;

/** Ce dont l'administrateur n'a pas encore été prévenu. */
public record ANotifier(List<AlerteResume> alertes, List<UUID> contestations) {

    public ANotifier {
        alertes = List.copyOf(alertes);
        contestations = List.copyOf(contestations);
    }

    public boolean vide() {
        return alertes.isEmpty() && contestations.isEmpty();
    }

    public long nombre(Motif motif) {
        return alertes.stream().filter(alerte -> alerte.motif() == motif).count();
    }
}
