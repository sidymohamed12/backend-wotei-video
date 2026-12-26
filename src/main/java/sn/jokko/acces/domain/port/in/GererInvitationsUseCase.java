package sn.jokko.acces.domain.port.in;

import java.util.UUID;
import sn.jokko.acces.domain.command.CreerInvitationCommand;
import sn.jokko.acces.domain.model.InvitationCreee;
import sn.jokko.acces.domain.model.ReglagesInvitation;

/** Codes d'invitation, pour l'administrateur. */
public interface GererInvitationsUseCase {

    ReglagesInvitation consulter();

    InvitationCreee creer(CreerInvitationCommand command);

    /** Le code ne marche plus. Les personnes déjà entrées restent. */
    void revoquer(UUID id);

    /** Réserver le site aux personnes invitées, ou l'ouvrir à tous. */
    void reserver(boolean surInvitation);
}
