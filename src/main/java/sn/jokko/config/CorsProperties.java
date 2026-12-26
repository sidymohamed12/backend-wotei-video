package sn.jokko.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Origines autorisées : une liste explicite, jamais de joker.
 *
 * @param allowedOrigins le site public
 * @param portAdmin seul port de la machine locale d'où l'administration peut être utilisée (ADR 0018)
 */
@Validated
@ConfigurationProperties("app.cors")
public record CorsProperties(
        @NotEmpty List<@Pattern(regexp = "https?://[^*/\\s]+", message = "origine complète attendue, sans joker") String>
                allowedOrigins,
        @DefaultValue("7943") @Min(1024) @Max(65535) int portAdmin,
        @NotEmpty List<String> allowedMethods,
        @NotEmpty List<String> allowedHeaders,
        List<String> exposedHeaders,
        boolean allowCredentials,
        @Positive long maxAgeSeconds) {

    /** Toutes les routes de l'administration. */
    public static final String CHEMINS_ADMIN = "/api/v1/admin/**";

    public String origineAdmin() {
        return "http://localhost:" + portAdmin;
    }
}
