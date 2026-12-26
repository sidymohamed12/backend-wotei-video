package sn.jokko.moderation.domain.command;

import java.util.UUID;
import sn.jokko.moderation.domain.model.Motif;

public record SignalerCommand(UUID auteurId, UUID rencontreId, Motif motif) {
}
