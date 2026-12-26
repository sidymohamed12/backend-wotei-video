package sn.jokko.shared.infrastructure.telegram;

import java.util.Map;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import sn.jokko.shared.domain.port.out.MessageAdminPort;

public class TelegramAdapter implements MessageAdminPort {

    private final RestClient client;
    private final TelegramProperties properties;

    public TelegramAdapter(RestClient.Builder builder, TelegramProperties properties) {
        this.client = builder.baseUrl(properties.url() + "/bot" + properties.jeton()).build();
        this.properties = properties;
    }

    @Override
    public void envoyerEnPrive(String texte) {
        envoyer(properties.discussion(), texte);
    }

    @Override
    public void envoyerAlerte(String texte) {
        envoyer(properties.discussionAlertes(), texte);
    }

    private void envoyer(String discussion, String texte) {
        try {
            client.post()
                    .uri("/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", discussion, "text", texte))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            // Ni cause ni message d'origine : ils contiennent l'adresse, donc le jeton du robot.
            throw new DataAccessResourceFailureException(
                    "Telegram injoignable (" + exception.getClass().getSimpleName() + ")");
        }
    }
}
