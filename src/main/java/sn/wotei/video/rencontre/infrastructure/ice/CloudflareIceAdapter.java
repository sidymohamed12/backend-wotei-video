package sn.wotei.video.rencontre.infrastructure.ice;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import sn.wotei.video.rencontre.domain.model.AccesIce;
import sn.wotei.video.rencontre.domain.model.ServeurIce;
import sn.wotei.video.rencontre.domain.port.out.ServeursIcePort;

/** Demande à Cloudflare des identifiants de relais de courte durée. */
public class CloudflareIceAdapter implements ServeursIcePort {

    private static final String CHEMIN = "/v1/turn/keys/{cle}/credentials/generate-ice-servers";

    private final RestClient client;
    private final RelaisProperties properties;

    public CloudflareIceAdapter(RestClient.Builder builder, RelaisProperties properties) {
        this.client = builder
                .baseUrl(properties.url())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.cleSecret())
                .build();
        this.properties = properties;
    }

    @Override
    public AccesIce creerAcces() {
        Reponse reponse = client.post()
                .uri(CHEMIN, properties.cleId())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("ttl", properties.dureeIdentifiants().toSeconds()))
                .retrieve()
                .body(Reponse.class);
        if (reponse == null || reponse.iceServers() == null) {
            throw new IllegalStateException("Réponse de relais vide");
        }
        return new AccesIce(reponse.iceServers(), properties.force());
    }

    record Reponse(List<ServeurIce> iceServers) {
    }
}
