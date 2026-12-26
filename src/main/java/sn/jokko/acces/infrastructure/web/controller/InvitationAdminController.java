package sn.jokko.acces.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import sn.jokko.acces.infrastructure.web.dto.request.CreerInvitationRequest;
import sn.jokko.acces.infrastructure.web.dto.request.ReserverSiteRequest;
import sn.jokko.acces.infrastructure.web.dto.response.InvitationCreeeResponse;
import sn.jokko.acces.infrastructure.web.dto.response.InvitationsResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Administration : invitations", description = "Codes d'invitation et ouverture du site")
@RequestMapping(InvitationAdminController.BASE_PATH)
public interface InvitationAdminController {

    String BASE_PATH = "/api/v1/admin/invitations";

    @Operation(summary = "Voir les invitations",
            description = "Les 100 plus récentes. Les codes eux-mêmes ne sont jamais rendus.")
    @ApiResponse(responseCode = "200", description = "Réglage et invitations")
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
    InvitationsResponse consulter();

    @Operation(summary = "Créer un code",
            description = "Le code n'est montré qu'ici : seule son empreinte est gardée.")
    @ApiResponse(responseCode = "201", description = "Code créé")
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
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<InvitationCreeeResponse> creer(@Valid @RequestBody CreerInvitationRequest demande);

    @Operation(summary = "Retirer un code",
            description = "Le code ne marche plus. Les personnes déjà entrées restent.")
    @ApiResponse(responseCode = "204", description = "Code retiré")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "404", description = "INVITATION_INCONNUE",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @DeleteMapping("/{id}")
    ResponseEntity<Void> revoquer(
            @Parameter(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID id);

    @Operation(summary = "Réserver ou ouvrir le site",
            description = "Ne concerne que les nouveaux visiteurs.")
    @ApiResponse(responseCode = "204", description = "Réglage enregistré")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "409", description = "INVITATION_IMPOSEE : la configuration du serveur exige un code",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PutMapping(path = "/reglage", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> reserver(@Valid @RequestBody ReserverSiteRequest demande);
}
