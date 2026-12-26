package sn.jokko.rencontre.domain.model;

import java.util.Objects;
import java.util.UUID;

/** La place d'un visiteur dans une rencontre en cours, avec son pays et celui de l'autre personne. */
public record Participation(
        UUID rencontreId, UUID visiteurId, UUID pairId, Role role, String pays, String paysPair) {

    public Participation {
        Objects.requireNonNull(rencontreId);
        Objects.requireNonNull(visiteurId);
        Objects.requireNonNull(pairId);
        Objects.requireNonNull(role);
        Objects.requireNonNull(pays);
        Objects.requireNonNull(paysPair);
    }

    public Participation vueDuPair() {
        Role rolePair = role == Role.INITIATEUR ? Role.REPONDANT : Role.INITIATEUR;
        return new Participation(rencontreId, pairId, visiteurId, rolePair, paysPair, pays);
    }
}
