package sn.wotei.video.rencontre.domain.model;

import java.util.List;

/** Serveurs à utiliser, et obligation ou non de passer par le relais pour masquer l'adresse IP. */
public record AccesIce(List<ServeurIce> serveurs, boolean relaisForce) {

    public AccesIce {
        serveurs = List.copyOf(serveurs);
    }
}
