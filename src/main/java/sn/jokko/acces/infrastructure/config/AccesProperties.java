package sn.jokko.acces.infrastructure.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param reglesVersion    à changer quand les règles changent : chacun devra les accepter à nouveau
 * @param codesInvitation  vide = ouvert à tous
 * @param cookieSecret     clé de signature du cookie ; la changer déconnecte tout le monde
 * @param visiteursAdressePartagee à partir de ce nombre de visiteurs en 24 h, une adresse IP n'est plus bannie (ADR 0025)
 */
@Validated
@ConfigurationProperties("app.acces")
public record AccesProperties(
        @NotBlank String reglesVersion,
        @NotNull List<String> codesInvitation,
        String cookieSecret,
        boolean cookieSecurise,
        @NotNull Duration cookieDuree,
        @Min(2) int visiteursAdressePartagee) {

    private static final int SECRET_MIN = 32;
    private static final String VALEUR_EXEMPLE = "change-me";

    @AssertTrue(message = "VISITEUR_COOKIE_SECRET doit contenir au moins 32 caractères et ne pas être la valeur d'exemple")
    public boolean isSecretSuffisant() {
        return cookieSecret != null && cookieSecret.length() >= SECRET_MIN
                && !cookieSecret.startsWith(VALEUR_EXEMPLE);
    }

    public boolean surInvitation() {
        return !codesInvitation.isEmpty();
    }

    /** Ni le secret ni les codes ne doivent finir dans un journal. */
    @Override
    public String toString() {
        return "AccesProperties[reglesVersion=" + reglesVersion + ", surInvitation=" + surInvitation() + "]";
    }
}
