package sn.jokko.administration.domain.model;

import java.time.LocalDate;
import java.util.List;

/**
 * Activité du site sur une période. Des nombres seulement, jamais une personne.
 *
 * @param pays dix pays au plus, ceux qui ont le plus de nouveaux visiteurs
 */
public record Statistiques(Situation situation, List<Jour> jours, List<ParMotif> motifs, List<ParPays> pays) {

    public Statistiques {
        jours = List.copyOf(jours);
        motifs = List.copyOf(motifs);
        pays = List.copyOf(pays);
    }

    /** En ce moment. */
    public record Situation(
            long personnesEnAppel, long bannissementsEnCours, long alertesATraiter, long contestationsOuvertes) {
    }

    public record Jour(LocalDate date, long nouveauxVisiteurs, long rencontres, long signalements, long bannissements) {
    }

    public record ParMotif(String motif, long signalements) {
    }

    public record ParPays(String code, String nom, long nouveauxVisiteurs) {
    }
}
