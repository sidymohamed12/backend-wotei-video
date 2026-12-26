package sn.jokko.moderation.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Service d'analyse et seuils. Les seuils sont vérifiés par {@code ReglesImages}. */
@Validated
@ConfigurationProperties("app.images")
public record ImagesProperties(
        @NotBlank String url,
        @NotBlank String jeton,
        @NotNull Duration delaiAppel,
        double seuilFlou,
        double seuilNudite,
        int temoinsMinimum,
        @Positive int parMinute) {

    @Override
    public String toString() {
        return "ImagesProperties[url=" + url + "]";
    }
}
