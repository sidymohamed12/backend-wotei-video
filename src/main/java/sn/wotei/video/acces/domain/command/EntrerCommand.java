package sn.wotei.video.acces.domain.command;

import java.util.UUID;

/**
 * Demande d'entrée sur le site.
 *
 * @param visiteurConnu identifiant lu dans un cookie valide, ou null à la première visite
 */
public record EntrerCommand(
        UUID visiteurConnu, Conditions conditions, String pays, String jetonAntiRobot, String codeInvitation) {

    /** Ce que la personne déclare accepter. */
    public record Conditions(String reglesVersion, boolean majeurDeclare) {
    }
}
