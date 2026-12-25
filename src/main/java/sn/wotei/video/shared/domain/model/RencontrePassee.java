package sn.wotei.video.shared.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Une rencontre vue par l'un de ses participants.
 *
 * @param termineeLe null si elle est encore en cours
 */
public record RencontrePassee(UUID rencontreId, UUID pairId, Instant termineeLe, List<MessageChat> messages) {

    public RencontrePassee {
        messages = List.copyOf(messages);
    }

    public boolean termineeAvant(Instant limite) {
        return termineeLe != null && termineeLe.isBefore(limite);
    }
}
