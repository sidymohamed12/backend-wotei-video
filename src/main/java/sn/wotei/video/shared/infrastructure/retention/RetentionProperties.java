package sn.wotei.video.shared.infrastructure.retention;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Durées de conservation (ADR 0008). */
@Validated
@ConfigurationProperties("app.retention")
public record RetentionProperties(
        @NotNull Duration visiteurInactif,
        @NotNull Duration signalement,
        @NotNull Duration sanctionTerminee,
        @NotNull Duration journalAdmin) {
}
