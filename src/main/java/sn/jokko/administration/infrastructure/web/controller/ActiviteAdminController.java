package sn.jokko.administration.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sn.jokko.administration.infrastructure.web.dto.response.JournalResponse;
import sn.jokko.administration.infrastructure.web.dto.response.StatistiquesResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Administration : activité", description = "Statistiques et journal")
@RequestMapping("/api/v1/admin")
public interface ActiviteAdminController {

    @Operation(summary = "Voir les statistiques",
            description = "Des nombres seulement. 30 jours au plus : les signalements plus anciens sont supprimés.")
    @ApiResponse(responseCode = "200", description = "Situation et activité par jour")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @GetMapping(path = "/statistiques", produces = MediaType.APPLICATION_JSON_VALUE)
    StatistiquesResponse statistiques(
            @Parameter(description = "Nombre de jours, aujourd'hui compris", example = "7")
            @RequestParam(defaultValue = "7") @Min(1) @Max(30) int jours);

    @Operation(summary = "Lire le journal",
            description = "Ce que l'administrateur a lu et décidé, le plus récent d'abord.")
    @ApiResponse(responseCode = "200", description = "Une page du journal")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @GetMapping(path = "/journal", produces = MediaType.APPLICATION_JSON_VALUE)
    JournalResponse journal(
            @Parameter(description = "Numéro de page, à partir de 0. 50 éléments par page", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page);
}
