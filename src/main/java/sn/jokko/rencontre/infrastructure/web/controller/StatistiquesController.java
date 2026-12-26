package sn.jokko.rencontre.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import sn.jokko.rencontre.infrastructure.web.dto.response.EnLigneResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Statistiques", description = "Chiffres montrés à tout le monde. Routes publiques")
@RequestMapping(StatistiquesController.BASE_PATH)
public interface StatistiquesController {

    String BASE_PATH = "/api/v1/statistiques";
    String EN_LIGNE = "/en-ligne";

    @Operation(summary = "Compter les personnes en ligne",
            description = "Personnes sur la page de rencontre, en recherche ou en appel. Celles qui lisent seulement "
                    + "l'accueil ne comptent pas. Le site relit ce nombre toutes les 30 secondes.")
    @ApiResponse(responseCode = "200", description = "Nombre exact",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = EnLigneResponse.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @GetMapping(path = EN_LIGNE, produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<EnLigneResponse> compterEnLigne();
}
