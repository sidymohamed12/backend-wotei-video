package sn.jokko.acces.domain.exception;

import sn.jokko.shared.domain.exception.ConflictException;

public class SuspensionEnCoursException extends ConflictException {

    public SuspensionEnCoursException() {
        super("SUSPENSION_EN_COURS", "Vos données pourront être effacées à la fin de votre suspension.");
    }
}
