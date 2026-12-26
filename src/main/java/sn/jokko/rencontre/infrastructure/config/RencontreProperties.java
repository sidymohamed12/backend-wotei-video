package sn.jokko.rencontre.infrastructure.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param dureeEtat        oubli d'un visiteur qui ne donne plus signe de vie
 * @param silenceMax       fermeture d'une connexion sans aucun message
 * @param delaiReprise     temps laissé pour revenir dans la rencontre après une coupure
 * @param dureeChat        copie du chat gardée après le dernier message, en cas de signalement
 * @param delaiRetrouver   temps pendant lequel on préfère quelqu'un d'autre à une personne qu'on vient de quitter
 * @param recroiserMinutes minutes pendant lesquelles deux personnes ne peuvent pas se recroiser, même seules en
 *                         ligne. Vide ou 0 : elles se recroisent tout de suite
 */
@Validated
@ConfigurationProperties("app.rencontre")
public record RencontreProperties(
        @NotNull Duration dureeEtat,
        @NotNull Duration silenceMax,
        @NotNull Duration delaiReprise,
        @NotNull Duration dureeChat,
        @NotNull Duration delaiRetrouver,
        @PositiveOrZero Integer recroiserMinutes) {

    public Duration attenteAvantDeSeRecroiser() {
        return recroiserMinutes == null ? Duration.ZERO : Duration.ofMinutes(recroiserMinutes);
    }
}
