package sn.jokko.moderation.domain.command;

import java.util.UUID;

/**
 * Image reçue par un visiteur pendant un appel. Elle montre l'autre personne, jamais l'auteur de l'envoi.
 * Classe simple : un tableau d'octets n'a pas sa place dans un record.
 */
public final class AnalyserImageCommand {

    public static final int TAILLE_MAX = 100 * 1024;

    private final UUID auteurId;
    private final UUID rencontreId;
    private final byte[] jpeg;

    public AnalyserImageCommand(UUID auteurId, UUID rencontreId, byte[] jpeg) {
        this.auteurId = auteurId;
        this.rencontreId = rencontreId;
        this.jpeg = jpeg.clone();
    }

    public UUID auteurId() {
        return auteurId;
    }

    public UUID rencontreId() {
        return rencontreId;
    }

    public byte[] jpeg() {
        return jpeg.clone();
    }

    /** Tout JPEG commence par ces trois octets. */
    public boolean recevable() {
        return jpeg.length > 3 && jpeg.length <= TAILLE_MAX
                && jpeg[0] == (byte) 0xFF && jpeg[1] == (byte) 0xD8 && jpeg[2] == (byte) 0xFF;
    }
}
