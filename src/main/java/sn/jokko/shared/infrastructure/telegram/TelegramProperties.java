package sn.jokko.shared.infrastructure.telegram;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.telegram")
public record TelegramProperties(
        boolean obligatoire,
        String jeton,
        String discussion,
        String discussionAlertes,
        @NotNull String url,
        @NotNull Duration delaiAppel) {

    /** Sans groupe d'alertes, tout arrive dans la discussion privée de l'administrateur. */
    public TelegramProperties {
        discussionAlertes = StringUtils.hasText(discussionAlertes) ? discussionAlertes : discussion;
    }

    public boolean configure() {
        return StringUtils.hasText(jeton) && StringUtils.hasText(discussion);
    }

    @AssertTrue(message = "Telegram obligatoire sans TELEGRAM_BOT_TOKEN ni TELEGRAM_CHAT_ID")
    public boolean isUtilisable() {
        return !obligatoire || configure();
    }

    @Override
    public String toString() {
        return "TelegramProperties[obligatoire=" + obligatoire + ", configure=" + configure() + "]";
    }
}
