package sn.jokko.acces.domain.port.out;

/** Règles d'entrée en vigueur. */
public interface ReglesAccesPort {

    String versionEnVigueur();

    boolean accepteInvitation(String code);
}
