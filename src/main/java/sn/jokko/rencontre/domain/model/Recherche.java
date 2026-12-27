package sn.jokko.rencontre.domain.model;

import java.util.Objects;

/** Ce qu'un visiteur en attente apporte à l'appariement : son pays et le type d'appel voulu. */
public record Recherche(String pays, TypeAppel type) {

    public Recherche {
        Objects.requireNonNull(pays);
        Objects.requireNonNull(type);
    }
}
