package sn.wotei.video.moderation.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import sn.wotei.video.moderation.infrastructure.web.dto.request.ContesterRequest;
import sn.wotei.video.moderation.infrastructure.web.dto.response.SanctionResponse;
import sn.wotei.video.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Suspensions", description = "Voir et contester sa propre suspension")
@RequestMapping("/api/v1/sanctions")
public interface SanctionController {

    @Operation(summary = "Voir sa suspension en cours",
            description = "Liste vide si la personne n'est pas suspendue. À appeler après une fermeture 4403.")
    @ApiResponse(responseCode = "200", description = "Suspension en cours, ou liste vide")
    @ApiResponse(responseCode = "401", description = "Visiteur inconnu : passer d'abord par l'entrée du site",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @GetMapping(path = "/moi", produces = MediaType.APPLICATION_JSON_VALUE)
    List<SanctionResponse> consulter(@Parameter(hidden = true) Principal visiteur);

    @Operation(summary = "Contester sa suspension",
            description = "Une seule contestation par suspension. La suspension continue pendant l'examen.")
    @ApiResponse(responseCode = "204", description = "Contestation enregistrée")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Visiteur inconnu : passer d'abord par l'entrée du site",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "404", description = "SANCTION_INCONNUE",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "409", description = "DEJA_CONTESTEE",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(path = "/{sanctionId}/contestations", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> contester(
            @Parameter(hidden = true) Principal visiteur,
            @Parameter(description = "Identifiant de la suspension",
                    example = "5a3f8a56-1d1c-4b5e-8f0e-2a6d6a1f9c33") @PathVariable UUID sanctionId,
            @Valid @RequestBody ContesterRequest demande);
}
