package sn.jokko.moderation.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sn.jokko.moderation.infrastructure.web.dto.request.DeciderRequest;
import sn.jokko.moderation.infrastructure.web.dto.request.TraiterAlerteRequest;
import sn.jokko.moderation.infrastructure.web.dto.response.AlerteDetailResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.AlerteResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.ContestationDetailResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.ContestationResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Administration : dossiers", description = "Alertes graves et contestations")
@RequestMapping("/api/v1/admin")
public interface DossierAdminController {

    @Operation(summary = "Lister les alertes graves",
            description = "Motifs MINEUR et CHANTAGE. 100 au plus, les plus récentes d'abord.")
    @ApiResponse(responseCode = "200", description = "Alertes, sans le contenu du chat")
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
    @GetMapping(path = "/alertes", produces = MediaType.APPLICATION_JSON_VALUE)
    List<AlerteResponse> alertes(
            @Parameter(description = "Vrai pour revoir les alertes déjà traitées", example = "false")
            @RequestParam(defaultValue = "false") boolean traitees);

    @Operation(summary = "Ouvrir une alerte",
            description = "Montre la copie du chat. La lecture est inscrite au journal.")
    @ApiResponse(responseCode = "200", description = "Alerte et preuve")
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
    @GetMapping(path = "/alertes/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    AlerteDetailResponse alerte(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id);

    @Operation(summary = "Traiter une alerte",
            description = "Une seule fois par alerte. Sans conservation, la preuve suit la suppression automatique.")
    @ApiResponse(responseCode = "204", description = "Alerte traitée")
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
    @ApiResponse(responseCode = "409", description = "DEJA_TRAITE",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(path = "/alertes/{id}/traitement", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> traiter(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id,
            @Valid @RequestBody TraiterAlerteRequest demande);

    @Operation(summary = "Lister les contestations",
            description = "100 au plus. Ouvertes : les plus anciennes d'abord. Décidées : les plus récentes d'abord.")
    @ApiResponse(responseCode = "200", description = "Contestations à examiner")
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
    @GetMapping(path = "/contestations", produces = MediaType.APPLICATION_JSON_VALUE)
    List<ContestationResponse> contestations(
            @Parameter(description = "Faux pour revoir celles qui sont décidées", example = "true")
            @RequestParam(defaultValue = "true") boolean ouvertes);

    @Operation(summary = "Ouvrir une contestation",
            description = "Montre l'explication et les signalements en cause. La lecture est inscrite au journal.")
    @ApiResponse(responseCode = "200", description = "Contestation et preuves")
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
    @GetMapping(path = "/contestations/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    ContestationDetailResponse contestation(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id);

    @Operation(summary = "Décider d'une contestation",
            description = "ANNULEE lève la suspension tout de suite. La décision est définitive.")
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
    @ApiResponse(responseCode = "409", description = "DEJA_TRAITE",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(path = "/contestations/{id}/decision", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> decider(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id,
            @Valid @RequestBody DeciderRequest demande);
}
