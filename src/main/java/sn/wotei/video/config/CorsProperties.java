package sn.wotei.video.config;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Origines autorisées du front : une liste explicite, jamais de joker. */
@Validated
@ConfigurationProperties("app.cors")
public record CorsProperties(
        @NotEmpty List<@Pattern(regexp = "https?://[^*/\\s]+", message = "origine complète attendue, sans joker") String>
                allowedOrigins,
        @NotEmpty List<String> allowedMethods,
        @NotEmpty List<String> allowedHeaders,
        List<String> exposedHeaders,
        boolean allowCredentials,
        @Positive long maxAgeSeconds) {
}
