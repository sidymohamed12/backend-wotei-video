package sn.wotei.video.shared.infrastructure.ratelimit;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.rate-limit")
public record RateLimitProperties(
        @Positive long defautParMinute,
        @Positive long sensibleParMinute,
        @NotNull List<String> cheminsSensibles,
        @NotNull Duration delaiRedis) {

    public boolean isSensitive(String path) {
        return cheminsSensibles.stream().anyMatch(path::startsWith);
    }
}
