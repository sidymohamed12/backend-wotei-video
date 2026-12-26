package sn.jokko.acces.domain.port.out;

/** Règles d'entrée en vigueur. */
public interface ReglesAccesPort {

    String versionEnVigueur();

    /** Vrai si un nouveau visiteur doit donner un code. */
    boolean surInvitation();

    /** Vrai si la configuration du serveur l'exige, quel que soit le réglage de l'administrateur. */
    boolean invitationImposee();

    /** Vérifie sans compter d'utilisation. */
    boolean accepteInvitation(String code);

    /** Compte une utilisation. Rend faux si le code vient d'être épuisé ou retiré. */
    boolean consommerInvitation(String code);
}
