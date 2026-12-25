package sn.wotei.video.rencontre.infrastructure.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param dureeEtat        oubli d'un visiteur qui ne donne plus signe de vie
 * @param silenceMax       fermeture d'une connexion sans aucun message
 * @param delaiReprise     temps laissé pour revenir dans la rencontre après une coupure
 * @param dureeChat        copie du chat gardée après le dernier message, en cas de signalement
 * @param delaiRetrouver   temps avant de pouvoir retomber sur la même personne
 * @param delaiRetrouverPeuDeMonde même délai quand peu de personnes attendent
 */
@Validated
@ConfigurationProperties("app.rencontre")
public record RencontreProperties(
        @NotNull Duration dureeEtat,
        @NotNull Duration silenceMax,
        @NotNull Duration delaiReprise,
        @NotNull Duration dureeChat,
        @NotNull Duration delaiRetrouver,
        @NotNull Duration delaiRetrouverPeuDeMonde,
        @Positive int seuilPeuDeMonde) {
}
