package sn.jokko.moderation.domain.model;

import java.util.List;
import java.util.UUID;

/** Ce dont l'administrateur n'a pas encore été prévenu. */
public record ANotifier(List<SignalementRecu> signalements, List<UUID> contestations) {

    public ANotifier {
        signalements = List.copyOf(signalements);
        contestations = List.copyOf(contestations);
    }

    public boolean vide() {
        return signalements.isEmpty() && contestations.isEmpty();
    }
}
