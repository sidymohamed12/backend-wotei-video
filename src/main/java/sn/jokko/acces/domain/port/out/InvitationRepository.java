package sn.jokko.acces.domain.port.out;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import sn.jokko.acces.domain.model.Invitation;

public interface InvitationRepository {

    /** Les 100 plus récentes. */
    List<Invitation> lister();

    void creer(Invitation invitation, String code);

    /** Rend faux si l'invitation n'existe pas. Déjà révoquée, elle garde sa première date. */
    boolean revoquer(UUID id, Instant date);

    boolean estUtilisable(String code, Instant date);

    /** Compte une utilisation. Rend faux si le code n'est plus utilisable, même pris au même instant par un autre. */
    boolean consommer(String code, Instant date);

    boolean siteReserve();

    void reserverSite(boolean surInvitation);
}
