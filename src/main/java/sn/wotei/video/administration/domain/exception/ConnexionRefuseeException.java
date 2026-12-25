package sn.wotei.video.administration.domain.exception;

import sn.wotei.video.shared.domain.exception.ForbiddenException;

/** Même message pour un mauvais mot de passe et un mauvais code : rien n'indique lequel est faux. */
public class ConnexionRefuseeException extends ForbiddenException {

    public ConnexionRefuseeException() {
        super("CONNEXION_REFUSEE", "Connexion refusée.");
    }
}
