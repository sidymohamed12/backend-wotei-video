package sn.jokko.acces.infrastructure.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import sn.jokko.acces.infrastructure.web.dto.request.EntrerRequest;
import sn.jokko.acces.infrastructure.web.dto.response.AccesResponse;
import sn.jokko.shared.infrastructure.web.doc.ProblemDetailDoc;

@Tag(name = "Accès", description = "Entrée sur le site, sans compte. Routes publiques")
@RequestMapping(AccesController.BASE_PATH)
public interface AccesController {

    String BASE_PATH = "/api/v1/acces";
    String VISITEURS = "/visiteurs";
    String MOI = VISITEURS + "/moi";

    String EXEMPLE_ENTREE = """
            {"reglesVersion": "2026-12-29", "majeurDeclare": true, "jetonTurnstile": "0.abc"}""";

    @Operation(summary = "Connaître les conditions d'entrée",
            description = "À appeler au chargement de la page d'accueil. Donne aussi le pays déduit de l'adresse IP. Pose aussi le cookie XSRF-TOKEN, et "
                    + "prolonge le cookie du visiteur s'il est déjà connu.")
    @ApiResponse(responseCode = "200", description = "Conditions d'entrée",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = AccesResponse.class)))
    @ApiResponse(responseCode = "403", description = "URL ouverte directement dans un navigateur",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "503", description = "Service momentanément indisponible",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AccesResponse> consulter(HttpServletRequest request);

    @Operation(summary = "Entrer sur le site",
            description = "Accepte les règles et déclare avoir 18 ans ou plus. Pose le cookie du visiteur, illisible "
                    + "en JavaScript. Rejouable : un visiteur déjà connu garde son identifiant. S'il porte déjà le "
                    + "cookie, l'en-tête X-XSRF-TOKEN est exigé.")
    @ApiResponse(responseCode = "204", description = "Entrée acceptée",
            headers = @Header(name = HttpHeaders.SET_COOKIE, description = "Cookie signé du visiteur",
                    schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "403",
            description = "INVITATION_INVALIDE, VERIFICATION_REFUSEE, origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "422", description = "MAJORITE_REQUISE, REGLES_PERIMEES ou PAYS_FERME",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "503", description = "Service momentanément indisponible",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @PostMapping(path = VISITEURS, consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> entrer(
            HttpServletRequest request,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    description = "Conditions acceptées",
                    content = @Content(schema = @Schema(implementation = EntrerRequest.class),
                            examples = @ExampleObject(name = "Première visite", value = EXEMPLE_ENTREE)))
            @Valid @RequestBody EntrerRequest entree);

    @Operation(summary = "Effacer ses données",
            description = "Efface le visiteur, son adresse IP chiffrée et ses participations, puis retire son cookie. "
                    + "Les signalements et les suspensions passées gardent leur durée habituelle. Rejouable. "
                    + "L'en-tête X-XSRF-TOKEN est exigé.")
    @ApiResponse(responseCode = "204", description = "Données effacées, ou visiteur déjà inconnu",
            headers = @Header(name = HttpHeaders.SET_COOKIE, description = "Cookie du visiteur, expiré",
                    schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "403", description = "Origine inconnue ou jeton CSRF absent",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "409",
            description = "SUSPENSION_EN_COURS, ou RENCONTRE_RECENTE tant que l'autre personne peut encore signaler",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "429", description = "Trop de requêtes",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @ApiResponse(responseCode = "503", description = "Service momentanément indisponible",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetailDoc.class)))
    @DeleteMapping(path = MOI)
    ResponseEntity<Void> effacer(HttpServletRequest request);
}
