package sn.wotei.video.shared.domain.port.out;

/** Prévient l'administrateur. Aucune donnée personnelle : le message passe par un service extérieur. */
public interface MessageAdminPort {

    void envoyer(String texte);
}
