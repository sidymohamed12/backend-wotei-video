package sn.jokko.administration.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import sn.jokko.administration.domain.model.Statistiques;

@Schema(name = "Statistiques", description = "Activité du site, sans aucune donnée personnelle")
public record StatistiquesResponse(
        @Schema(description = "En ce moment") SituationResponse situation,
        @Schema(description = "Du plus ancien jour à aujourd'hui") List<JourResponse> jours,
        @Schema(description = "Signalements par motif, sur la période") List<MotifResponse> motifs,
        @Schema(description = "Dix premiers pays, sur la période") List<PaysResponse> pays) {

    public static StatistiquesResponse de(Statistiques statistiques) {
        Statistiques.Situation situation = statistiques.situation();
        return new StatistiquesResponse(
                new SituationResponse(situation.personnesEnAppel(), situation.bannissementsEnCours(),
                        situation.alertesATraiter(), situation.contestationsOuvertes()),
                statistiques.jours().stream().map(jour -> new JourResponse(jour.date(), jour.nouveauxVisiteurs(),
                        jour.rencontres(), jour.signalements(), jour.bannissements())).toList(),
                statistiques.motifs().stream()
                        .map(motif -> new MotifResponse(motif.motif(), motif.signalements())).toList(),
                statistiques.pays().stream()
                        .map(pays -> new PaysResponse(pays.code(), pays.nom(), pays.nouveauxVisiteurs())).toList());
    }

    @Schema(name = "Situation", description = "Situation en ce moment")
    public record SituationResponse(
            @Schema(description = "Personnes en appel", example = "12") long personnesEnAppel,
            @Schema(description = "Bannissements en cours", example = "3") long bannissementsEnCours,
            @Schema(description = "Alertes graves à traiter", example = "1") long alertesATraiter,
            @Schema(description = "Contestations ouvertes", example = "0") long contestationsOuvertes) {
    }

    @Schema(name = "Jour", description = "Activité d'un jour")
    public record JourResponse(
            @Schema(description = "Jour", example = "2026-12-26") LocalDate date,
            @Schema(description = "Nouveaux visiteurs", example = "40") long nouveauxVisiteurs,
            @Schema(description = "Rencontres démarrées", example = "210") long rencontres,
            @Schema(description = "Signalements", example = "4") long signalements,
            @Schema(description = "Bannissements", example = "1") long bannissements) {
    }

    @Schema(name = "StatistiqueMotif", description = "Signalements d'un motif")
    public record MotifResponse(
            @Schema(description = "Motif", example = "SPAM") String motif,
            @Schema(description = "Nombre", example = "4") long signalements) {
    }

    @Schema(name = "StatistiquePays", description = "Nouveaux visiteurs d'un pays")
    public record PaysResponse(
            @Schema(description = "Code ISO. ZZ s'il est inconnu", example = "SN") String code,
            @Schema(description = "Nom", example = "Sénégal") String nom,
            @Schema(description = "Nombre", example = "40") long nouveauxVisiteurs) {
    }
}
