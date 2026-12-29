package sn.jokko.rencontre.domain.port.out;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.model.RaisonFin;
import sn.jokko.rencontre.domain.model.RencontreOuverte;

public interface RencontreRepository {

    void enregistrer(Participation initiateur, Instant demarreeLe);

    /** Rend vrai pour le seul appel qui termine réellement la rencontre. */
    boolean terminer(UUID rencontreId, RaisonFin raison, Instant termineeLe);

    /** Sans fin enregistrée, et commencées avant cette date. */
    List<RencontreOuverte> ouvertesAvant(Instant date);

    /** Efface ses participations. La rencontre reste, sans lien avec lui. */
    void oublier(UUID visiteurId);
}
