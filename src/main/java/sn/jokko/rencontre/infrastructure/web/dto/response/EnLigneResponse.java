package sn.jokko.rencontre.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "EnLigne", description = "Fréquentation du site en ce moment")
public record EnLigneResponse(
        @Schema(description = "Personnes en recherche ou en appel. Nombre exact", example = "12")
        int enLigne) {
}
