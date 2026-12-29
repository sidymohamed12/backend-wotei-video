package sn.jokko.shared.domain.port.out;

import java.net.InetAddress;
import java.util.Optional;
import java.util.UUID;

/** Reconnaît une machine à son adresse IP, sans garder l'adresse : seule une empreinte secrète est enregistrée. */
public interface AdresseVisiteurPort {

    /** Retient l'adresse de la connexion qui s'ouvre. Remplace la précédente. */
    void retenir(UUID visiteurId, InetAddress adresse);

    /** Empreinte de sa dernière adresse, vide s'il ne s'est jamais connecté. */
    Optional<String> empreinteDe(UUID visiteurId);

    /**
     * Empreinte de son adresse si elle désigne bien une personne. Vide quand plusieurs visiteurs s'en servent
     * (opérateur mobile, école, cybercafé) : bannir l'adresse bannirait alors des innocents (ADR 0025).
     */
    Optional<String> empreintePropre(UUID visiteurId);
}
