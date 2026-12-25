package sn.wotei.video.moderation.domain.command;

import java.util.UUID;
import sn.wotei.video.moderation.domain.model.Motif;

public record SignalerCommand(UUID auteurId, UUID rencontreId, Motif motif) {
}
