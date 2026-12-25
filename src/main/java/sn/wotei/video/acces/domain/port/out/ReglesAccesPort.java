package sn.wotei.video.acces.domain.port.out;

/** Règles d'entrée en vigueur. */
public interface ReglesAccesPort {

    String versionEnVigueur();

    boolean accepteInvitation(String code);
}
