package sn.jokko.shared.domain.event;

import java.util.UUID;

/** Ce visiteur a demandé l'effacement de ses données. Publié aussi au rejeu : les consommateurs doivent être rejouables. */
public record VisiteurEfface(UUID visiteurId) {
}
