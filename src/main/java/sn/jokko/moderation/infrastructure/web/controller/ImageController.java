package sn.jokko.moderation.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.io.InputStream;
import java.security.Principal;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import sn.jokko.moderation.infrastructure.web.dto.response.VerdictResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Images", description = "Détection de nudité au début d'un appel, et après un signalement")
@RequestMapping("/api/v1/rencontres/{rencontreId}/images")
public interface ImageController {

    @Operation(summary = "Faire vérifier une image de l'autre personne",
            description = "Le corps est l'image JPEG elle-même. Elle est notée puis oubliée, jamais enregistrée. "
                    + "Tant qu'aucune réponse SURE n'est arrivée, le site garde la vidéo floue. "
                    + "NUDITE vaut un signalement automatique : la rencontre se termine pour les deux. "
                    + "Après un signalement pour nudité, le site envoie aussi ses dernières captures, une par une, "
                    + "jusqu'à 10 minutes après la fin : la note la plus haute au-dessus du seuil confirme ce "
                    + "signalement, sans en créer un second.")
    @RequestBody(required = true, description = "JPEG de 100 Ko au plus, 1920 pixels de côté au plus",
            content = @Content(mediaType = MediaType.IMAGE_JPEG_VALUE,
                    schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "200", description = "Verdict",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = VerdictResponse.class)))
    @ApiResponse(responseCode = "401", description = "Visiteur inconnu : passer d'abord par l'entrée du site",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403", description = "Origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "404", description = "RENCONTRE_INCONNUE",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "415", description = "Le type envoyé n'est pas image/jpeg",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "422", description = "IMAGE_INVALIDE ou SIGNALEMENT_TARDIF",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "TROP_D_IMAGES ou TROP_DE_REQUETES",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "503", description = "Analyse indisponible : garder la vidéo floue",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(consumes = MediaType.IMAGE_JPEG_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    VerdictResponse analyser(
            @Parameter(hidden = true) Principal visiteur,
            @Parameter(description = "Rencontre en cours, ou terminée depuis moins de 10 minutes", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
            @PathVariable UUID rencontreId,
            @Parameter(hidden = true) InputStream image) throws IOException;
}
