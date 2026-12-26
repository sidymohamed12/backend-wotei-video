package sn.jokko.acces.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(name = "ReserverSite", description = "Ouverture du site aux nouveaux visiteurs")
public record ReserverSiteRequest(
        @Schema(description = "Vrai pour exiger un code, faux pour ouvrir à tous", example = "true")
        @NotNull Boolean surInvitation) {
}
