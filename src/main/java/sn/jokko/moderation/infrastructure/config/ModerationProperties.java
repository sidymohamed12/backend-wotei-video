package sn.jokko.moderation.infrastructure.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.moderation")
public record ModerationProperties(
        @NotNull Duration delaiSignalement,
        @Positive int seuilSignalements,
        @NotNull Duration fenetre,
        @NotNull Duration memoire,
        @NotNull Duration dureeBannissement,
        @NotNull Duration dureeGrave,
        @NotNull Duration conservationPreuves,
        @NotNull Duration preavisPreuves) {
}
