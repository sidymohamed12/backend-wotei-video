package sn.jokko.moderation.domain.command;

import java.util.UUID;
import sn.jokko.moderation.domain.model.Motif;

/** @param noteImage note de nudité, ou null quand c'est la personne qui signale */
public record SignalerCommand(UUID auteurId, UUID rencontreId, Motif motif, Double noteImage) {

    public static SignalerCommand parPersonne(UUID auteurId, UUID rencontreId, Motif motif) {
        return new SignalerCommand(auteurId, rencontreId, motif, null);
    }

    public static SignalerCommand parImage(UUID auteurId, UUID rencontreId, double note) {
        return new SignalerCommand(auteurId, rencontreId, Motif.NUDITE, note);
    }

    public boolean vientDUneImage() {
        return noteImage != null;
    }
}
