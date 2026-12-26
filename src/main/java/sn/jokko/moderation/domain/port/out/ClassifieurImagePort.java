package sn.jokko.moderation.domain.port.out;

public interface ClassifieurImagePort {

    /** Note de nudité entre 0 et 1. */
    double noterNudite(byte[] jpeg);
}
