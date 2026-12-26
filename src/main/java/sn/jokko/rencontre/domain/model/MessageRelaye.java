package sn.jokko.rencontre.domain.model;

import java.util.UUID;

/** Un message filtré, à transmettre au pair. */
public record MessageRelaye(UUID pairId, String texte) {
}
