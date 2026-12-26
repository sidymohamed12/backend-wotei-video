package sn.jokko.moderation.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.infrastructure.web.dto.request.BannirRequest;
import sn.jokko.moderation.infrastructure.web.dto.request.LeverRequest;
import sn.jokko.moderation.infrastructure.web.dto.response.AlerteDetailResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.BannissementCreeResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.BannissementDetailResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.BannissementsResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.SignalementsResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Administration : modération", description = "Tous les signalements et les bannissements")
@RequestMapping("/api/v1/admin")
public interface ModerationAdminController {

    String BANNISSEMENTS = "/bannissements";

    @Operation(summary = "Lister les signalements",
            description = "Tous les motifs, les plus récents d'abord, sans le contenu du chat.")
    @ApiResponse(responseCode = "200", description = "Une page de signalements")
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
    @GetMapping(path = "/signalements", produces = MediaType.APPLICATION_JSON_VALUE)
    SignalementsResponse signalements(
            @Parameter(description = "Un seul motif. Absent : tous", example = "HARCELEMENT")
            @RequestParam(required = false) Motif motif,
            @Parameter(description = "Numéro de page, à partir de 0. 50 éléments par page", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page);

    @Operation(summary = "Ouvrir un signalement",
            description = "Montre la copie du chat. La lecture est inscrite au journal.")
    @ApiResponse(responseCode = "200", description = "Signalement et preuve")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "404", description = "DOSSIER_INCONNU",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @GetMapping(path = "/signalements/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    AlerteDetailResponse signalement(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id);

    @Operation(summary = "Bannir la personne signalée",
            description = "Vaut aussi pour son adresse IP. La personne est coupée tout de suite.")
    @ApiResponse(responseCode = "201", description = "Personne bannie")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "404", description = "DOSSIER_INCONNU",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "409", description = "DEJA_BANNI : elle est déjà bannie au moins aussi longtemps",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(path = "/signalements/{id}/bannissement", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<BannissementCreeResponse> bannir(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id,
            @Valid @RequestBody BannirRequest demande);

    @Operation(summary = "Lister les bannissements",
            description = "Les plus récents d'abord.")
    @ApiResponse(responseCode = "200", description = "Une page de bannissements")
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
    @GetMapping(path = BANNISSEMENTS, produces = MediaType.APPLICATION_JSON_VALUE)
    BannissementsResponse bannissements(
            @Parameter(description = "Faux pour voir ceux qui sont terminés ou levés", example = "true")
            @RequestParam(defaultValue = "true") boolean enCours,
            @Parameter(description = "Numéro de page, à partir de 0. 50 éléments par page", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page);

    @Operation(summary = "Ouvrir un bannissement",
            description = "Montre les signalements qui l'ont précédé. La lecture est inscrite au journal.")
    @ApiResponse(responseCode = "200", description = "Bannissement et signalements")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "404", description = "DOSSIER_INCONNU",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @GetMapping(path = BANNISSEMENTS + "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    BannissementDetailResponse bannissement(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id);

    @Operation(summary = "Lever un bannissement",
            description = "La personne peut revenir tout de suite. Sa contestation ouverte reçoit la réponse ANNULEE.")
    @ApiResponse(responseCode = "204", description = "Bannissement levé")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "404", description = "DOSSIER_INCONNU",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "409", description = "BANNISSEMENT_TERMINE",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(path = BANNISSEMENTS + "/{id}/levee", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> lever(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id,
            @Valid @RequestBody LeverRequest demande);
}
