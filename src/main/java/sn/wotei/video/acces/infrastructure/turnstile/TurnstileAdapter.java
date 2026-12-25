package sn.wotei.video.acces.infrastructure.turnstile;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import sn.wotei.video.acces.domain.port.out.AntiRobotPort;

/** Fait valider par Cloudflare le jeton reçu du navigateur. L'adresse IP n'est pas transmise. */
@Slf4j
public class TurnstileAdapter implements AntiRobotPort {

    private final RestClient client;
    private final String secret;

    public TurnstileAdapter(RestClient.Builder builder, TurnstileProperties properties) {
        this.client = builder.baseUrl(properties.url()).build();
        this.secret = properties.secret();
    }

    @Override
    public boolean estHumain(String jeton) {
        if (!StringUtils.hasText(jeton)) {
            return false;
        }
        try {
            Reponse reponse = client.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("secret", secret, "response", jeton))
                    .retrieve()
                    // Un jeton mal formé donne un 400 avec le même corps : c'est un refus, pas une panne.
                    .onStatus(HttpStatusCode::is4xxClientError, (requete, refus) -> { })
                    .body(Reponse.class);
            if (reponse != null && reponse.success()) {
                return true;
            }
            log.warn("Anti-robot refusé : {}", reponse == null ? null : reponse.codes());
            return false;
        } catch (RestClientException exception) {
            throw new DataAccessResourceFailureException("Turnstile injoignable", exception);
        }
    }

    record Reponse(boolean success, @JsonProperty("error-codes") List<String> codes) {
    }
}
