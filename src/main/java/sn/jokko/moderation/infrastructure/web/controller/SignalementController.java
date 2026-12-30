package sn.jokko.moderation.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import sn.jokko.moderation.infrastructure.web.dto.request.SignalerRequest;
import sn.jokko.moderation.infrastructure.web.dto.response.SignalementResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Signalements", description = "Signaler l'autre personne d'une rencontre")
@RequestMapping("/api/v1/signalements")
public interface SignalementController {

    @Operation(summary = "Signaler une personne",
            description = "Termine la rencontre. Les deux personnes peuvent se recroiser. Le serveur joint sa copie "
                    + "du chat. Rejouable : signaler deux fois la même rencontre rend le même identifiant. "
                    + "Pour le motif NUDITE, le site envoie ensuite ses captures à la route des images.")
    @ApiResponse(responseCode = "201", description = "Signalement enregistré",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = SignalementResponse.class)))
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "401", description = "Visiteur inconnu : passer d'abord par l'entrée du site",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "404", description = "RENCONTRE_INCONNUE",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "422", description = "SIGNALEMENT_TARDIF : rencontre finie depuis plus de 10 minutes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<SignalementResponse> signaler(
            @Parameter(hidden = true) Principal visiteur, @Valid @RequestBody SignalerRequest demande);
}
