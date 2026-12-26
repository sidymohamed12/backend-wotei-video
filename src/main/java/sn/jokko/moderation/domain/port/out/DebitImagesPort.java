package sn.jokko.moderation.domain.port.out;

import java.util.UUID;

public interface DebitImagesPort {

    /** Compte un envoi. Faux si ce visiteur en a déjà trop fait depuis une minute. */
    boolean accepter(UUID visiteurId);
}
