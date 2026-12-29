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
import sn.jokko.moderation.infrastructure.web.dto.request.ReexaminerRequest;
import sn.jokko.moderation.infrastructure.web.dto.response.PreuvesResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Administration : preuves", description = "Preuves gelées, à réexaminer au bout de 2 ans au plus")
@RequestMapping("/api/v1/admin/preuves-gelees")
public interface PreuveAdminController {

    @Operation(summary = "Lister les preuves gelées",
            description = "La plus proche de son échéance d'abord, sans le contenu du chat.")
    @ApiResponse(responseCode = "200", description = "Une page de preuves")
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
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    PreuvesResponse lister(
            @Parameter(description = "Numéro de page, à partir de 0", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page);

    @Operation(summary = "Réexaminer une preuve gelée",
            description = "La garder repousse l'échéance. Lever le gel la rend à la suppression automatique.")
    @ApiResponse(responseCode = "204", description = "Décision enregistrée")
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
    @ApiResponse(responseCode = "409", description = "ALERTE_A_TRAITER si l'alerte n'est pas traitée, DEJA_TRAITE si le gel est déjà levé",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(path = "/{id}/reexamen", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> reexaminer(
            @Parameter(description = "Identifiant de l'alerte", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id,
            @Valid @RequestBody ReexaminerRequest demande);
}
