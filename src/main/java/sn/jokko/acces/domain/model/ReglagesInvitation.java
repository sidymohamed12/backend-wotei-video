package sn.jokko.acces.domain.model;

import java.util.List;

/**
 * @param surInvitation    vrai si un nouveau visiteur doit donner un code
 * @param imposeParServeur vrai si la configuration du serveur l'exige : le réglage ne peut pas l'enlever
 */
public record ReglagesInvitation(boolean surInvitation, boolean imposeParServeur, List<Invitation> invitations) {

    public ReglagesInvitation {
        invitations = List.copyOf(invitations);
    }
}
