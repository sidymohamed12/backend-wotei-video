package sn.wotei.video.config;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.cache")
public record CacheProperties(@NotNull Duration ttlDefaut) {
}
