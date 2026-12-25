package sn.wotei.video.moderation.infrastructure.config;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.moderation")
public record ModerationProperties(
        @NotNull Duration delaiSignalement,
        @Positive int seuilRapporteurs,
        @NotNull Duration fenetre,
        @NotNull Duration memoire,
        @NotEmpty List<Duration> durees) {
}
