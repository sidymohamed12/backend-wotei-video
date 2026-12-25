package sn.wotei.video.administration.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** BCrypt ne lit que 72 octets. */
@Schema(name = "MotDePasse", description = "Premier temps de la connexion")
public record MotDePasseRequest(
        @Schema(description = "Mot de passe administrateur", example = "une longue phrase secrète")
        @NotBlank @Size(max = 72) String motDePasse) {

    @Override
    public String toString() {
        return "MotDePasseRequest[]";
    }
}
