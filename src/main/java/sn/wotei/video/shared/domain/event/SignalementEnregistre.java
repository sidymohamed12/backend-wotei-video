package sn.wotei.video.shared.domain.event;

import java.util.UUID;

/** Publié aussi quand un signalement est rejoué : les consommateurs doivent être rejouables. */
public record SignalementEnregistre(UUID rencontreId, UUID auteurId) {
}
