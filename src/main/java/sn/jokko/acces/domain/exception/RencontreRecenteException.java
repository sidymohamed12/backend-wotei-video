package sn.jokko.acces.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class RencontreRecenteException extends ConflictException {

    public RencontreRecenteException() {
        super("RENCONTRE_RECENTE", "Vos données pourront être effacées quelques minutes après votre dernière rencontre.");
    }
}
