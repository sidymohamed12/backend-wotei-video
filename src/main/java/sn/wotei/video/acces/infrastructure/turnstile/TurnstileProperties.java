package sn.wotei.video.acces.infrastructure.turnstile;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

/** Anti-robot Cloudflare Turnstile. */
@Validated
@ConfigurationProperties("app.turnstile")
public record TurnstileProperties(
        boolean obligatoire, String cleSite, String secret, @NotNull String url, @NotNull Duration delaiAppel) {

    public boolean configure() {
        return StringUtils.hasText(cleSite) && StringUtils.hasText(secret);
    }

    @AssertTrue(message = "anti-robot obligatoire sans TURNSTILE_SITE_KEY ni TURNSTILE_SECRET")
    public boolean isUtilisable() {
        return !obligatoire || configure();
    }

    @Override
    public String toString() {
        return "TurnstileProperties[obligatoire=" + obligatoire + ", configure=" + configure() + "]";
    }
}
