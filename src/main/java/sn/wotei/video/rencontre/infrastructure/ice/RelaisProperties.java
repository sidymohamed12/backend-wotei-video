package sn.wotei.video.rencontre.infrastructure.ice;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

/** Relais vidéo Cloudflare (ADR 0002 et 0003). */
@Validated
@ConfigurationProperties("app.relais")
public record RelaisProperties(
        boolean force,
        String cleId,
        String cleSecret,
        @NotNull String url,
        @NotNull Duration dureeIdentifiants,
        @NotNull Duration delaiAppel,
        @NotNull List<String> stunSecours) {

    public boolean configure() {
        return StringUtils.hasText(cleId) && StringUtils.hasText(cleSecret);
    }

    /** Sans relais, chaque personne verrait l'adresse IP de l'autre : la production refuse alors de démarrer. */
    @AssertTrue(message = "relais forcé sans CLOUDFLARE_TURN_KEY_ID ni CLOUDFLARE_TURN_KEY_SECRET")
    public boolean isRelaisUtilisable() {
        return !force || configure();
    }

    @Override
    public String toString() {
        return "RelaisProperties[force=" + force + ", configure=" + configure() + "]";
    }
}
