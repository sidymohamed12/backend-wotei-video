package sn.wotei.video.administration.infrastructure.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** @param motDePasseHash empreinte BCrypt de coût 10 au moins, jamais le mot de passe */
@Validated
@ConfigurationProperties("app.admin")
public record AdminProperties(
        @NotNull @Pattern(regexp = "\\$2[aby]\\$(1\\d|2\\d|3[01])\\$[./A-Za-z0-9]{53}",
                message = "ADMIN_MOT_DE_PASSE_HASH doit être une empreinte BCrypt de coût 10 au moins")
        String motDePasseHash,
        @NotNull Duration dureeSession,
        @NotNull Duration dureeCode,
        @Positive int essaisCode,
        @Positive int codesParHeure) {

    @Override
    public String toString() {
        return "AdminProperties[dureeSession=" + dureeSession + "]";
    }
}
