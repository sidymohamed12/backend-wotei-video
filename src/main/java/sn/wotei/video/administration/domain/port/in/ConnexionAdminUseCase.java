package sn.wotei.video.administration.domain.port.in;

import java.util.UUID;

/** Connexion en deux temps : mot de passe, puis code reçu sur Telegram. */
public interface ConnexionAdminUseCase {

    /** Vérifie le mot de passe, envoie le code et rend l'identifiant de la demande. */
    UUID demander(String motDePasse);

    /** Vérifie le code et rend le jeton de session. */
    String confirmer(UUID demandeId, String code);

    boolean estOuverte(String jeton);

    void fermer(String jeton);
}
