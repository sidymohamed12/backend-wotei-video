package sn.wotei.video.moderation.domain.command;

import java.util.UUID;

/** @param conserver garder les preuves sans limite, par exemple pour la police */
public record TraiterAlerteCommand(UUID alerteId, String note, boolean suspendre, boolean conserver) {
}
