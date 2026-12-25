package sn.wotei.video.administration.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import sn.wotei.video.administration.infrastructure.web.dto.request.CodeRequest;
import sn.wotei.video.administration.infrastructure.web.dto.request.MotDePasseRequest;
import sn.wotei.video.administration.infrastructure.web.dto.response.DemandeResponse;
import sn.wotei.video.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Administration : connexion", description = "Mot de passe, puis code reçu sur Telegram")
@RequestMapping(ConnexionAdminController.BASE_PATH)
public interface ConnexionAdminController {

    String BASE_PATH = "/api/v1/admin/connexions";
    String CODES = "/codes";

    @Operation(summary = "Demander un code",
            description = "Vérifie le mot de passe, puis envoie un code à 6 chiffres sur Telegram, valable quelques minutes.")
    @ApiResponse(responseCode = "202", description = "Code envoyé")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "CONNEXION_REFUSEE, ou origine inconnue",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "503", description = "Telegram ou Redis ne répond pas",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<DemandeResponse> demander(@Valid @RequestBody MotDePasseRequest demande);

    @Operation(summary = "Confirmer le code",
            description = "Ouvre la session et pose un cookie illisible en JavaScript.")
    @ApiResponse(responseCode = "204", description = "Connecté")
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "CONNEXION_REFUSEE, ou origine inconnue",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "503", description = "Telegram ou Redis ne répond pas",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(path = CODES, consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> confirmer(@Valid @RequestBody CodeRequest demande);

    @Operation(summary = "Se déconnecter",
            description = "Ferme la session sur le serveur et efface le cookie.")
    @ApiResponse(responseCode = "204", description = "Déconnecté")
    @ApiResponse(responseCode = "401", description = "Administrateur non connecté",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Réservé à l'administrateur, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @DeleteMapping
    ResponseEntity<Void> fermer(@Parameter(hidden = true) HttpServletRequest requete);
}
