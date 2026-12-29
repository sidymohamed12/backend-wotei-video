package sn.jokko.moderation.domain.service;

import java.time.Duration;
import java.time.Instant;

/**
 * @param conservation temps maximal entre deux décisions de garder une preuve gelée
 * @param preavis      temps avant l'échéance où le rappel commence
 */
public record ReglesPreuves(Duration conservation, Duration preavis) {

    public ReglesPreuves {
        if (!conservation.isPositive() || preavis.isNegative() || preavis.compareTo(conservation) >= 0) {
            throw new IllegalArgumentException("Le préavis doit être plus court que la conservation");
        }
    }

    /** Une preuve gelée décidée avant cette date est à réexaminer bientôt. */
    public Instant limiteRappel(Instant date) {
        return date.minus(conservation).plus(preavis);
    }
}
