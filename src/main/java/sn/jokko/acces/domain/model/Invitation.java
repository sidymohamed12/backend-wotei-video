package sn.jokko.acces.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Un code d'invitation, sans le code lui-même : il n'est montré qu'à sa création.
 *
 * @param revoqueeLe null tant que l'administrateur ne l'a pas retiré
 */
public record Invitation(
        UUID id,
        String note,
        int utilisationsMax,
        int utilisations,
        Instant creeLe,
        Instant expireLe,
        Instant revoqueeLe) {
}
