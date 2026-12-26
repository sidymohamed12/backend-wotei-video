package sn.jokko.shared.infrastructure.localisation;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

/**
 * Pays déduit de l'adresse IP (ADR 0015).
 *
 * @param dossier   dossier des fichiers ipv4.csv et ipv6.csv
 * @param parDefaut pays d'une adresse introuvable, comme celles d'un réseau local
 */
@Validated
@ConfigurationProperties("app.localisation")
public record LocalisationProperties(
        boolean obligatoire, String dossier, @NotNull @Pattern(regexp = "[A-Z]{2}") String parDefaut) {

    public boolean configure() {
        return StringUtils.hasText(dossier);
    }

    @AssertTrue(message = "localisation obligatoire sans PAYS_IP_DOSSIER")
    public boolean isUtilisable() {
        return !obligatoire || configure();
    }
}
