package sn.jokko.acces.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "Acces", description = "Ce que la page d'accueil doit demander avant d'entrer")
public record AccesResponse(
        @Schema(description = "Vrai si la personne peut démarrer sans rien remplir", example = "false")
        boolean pret,

        @Schema(description = "Version des règles en vigueur", example = "2026-12-26")
        String reglesVersion,

        @Schema(description = "Vrai si un code d'invitation est exigé des nouveaux", example = "false")
        boolean surInvitation,

        @Schema(description = "Clé publique du widget Turnstile. Vide si l'anti-robot est désactivé",
                example = "1x00000000000000000000AA")
        String cleTurnstile,

        @Schema(description = "Pays déduit de l'adresse IP, code ISO à deux lettres. ZZ s'il est inconnu",
                example = "SN")
        String pays) {
}
