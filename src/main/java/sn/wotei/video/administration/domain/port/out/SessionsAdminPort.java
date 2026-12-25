package sn.wotei.video.administration.domain.port.out;

import java.util.UUID;

/** Codes et sessions. Tout expire seul, et rien n'est gardé en clair. */
public interface SessionsAdminPort {

    /** Rend faux si trop de codes ont été demandés depuis une heure. */
    boolean retenirCode(UUID demandeId, String code);

    /** Vrai une seule fois, pour le bon code et avant trop d'essais. */
    boolean consommerCode(UUID demandeId, String code);

    void ouvrir(String jeton);

    boolean estOuverte(String jeton);

    void fermer(String jeton);
}
