package sn.jokko.rencontre.infrastructure.config;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param dureeEtat        oubli d'un visiteur qui ne donne plus signe de vie
 * @param silenceMax       fermeture d'une connexion sans aucun message
 * @param delaiReprise     temps laissé pour revenir dans la rencontre après une coupure
 * @param dureeChat        copie du chat gardée après le dernier message, en cas de signalement
 * @param delaiRetrouver   temps pendant lequel on préfère quelqu'un d'autre à une personne qu'on vient de quitter
 */
@Validated
@ConfigurationProperties("app.rencontre")
public record RencontreProperties(
        @NotNull Duration dureeEtat,
        @NotNull Duration silenceMax,
        @NotNull Duration delaiReprise,
        @NotNull Duration dureeChat,
        @NotNull Duration delaiRetrouver) {
}
