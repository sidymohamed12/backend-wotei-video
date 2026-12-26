package sn.jokko.shared.domain.port.out;

/** Écrit à l'administration. Aucune donnée personnelle : le message passe par un service extérieur. */
public interface MessageAdminPort {

    /** Pour l'administrateur seul : ce message peut contenir un code de connexion. */
    void envoyerEnPrive(String texte);

    /** Pour toute l'équipe : jamais de code de connexion ici. */
    void envoyerAlerte(String texte);
}
