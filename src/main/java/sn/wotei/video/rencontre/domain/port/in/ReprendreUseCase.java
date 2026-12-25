package sn.wotei.video.rencontre.domain.port.in;

import java.util.UUID;

/** Survie d'une rencontre à une coupure courte de la connexion. */
public interface ReprendreUseCase {

    /** La connexion est perdue ou remplacée : la rencontre en cours attend la reprise, puis se termine. */
    void suspendre(UUID visiteurId);

    /** Le visiteur est revenu dans la même rencontre. */
    void reprendre(UUID visiteurId, UUID rencontreId);

    /** Le visiteur est revenu, mais cherche quelqu'un d'autre : termine la rencontre suspendue, s'il y en a une. */
    void renoncer(UUID visiteurId);
}
