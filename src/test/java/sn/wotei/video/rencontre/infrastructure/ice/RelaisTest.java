package sn.wotei.video.rencontre.infrastructure.ice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import sn.wotei.video.rencontre.domain.model.AccesIce;

class RelaisTest {

    private static final String SECRET = "secret-de-test";
    private static final String REPONSE = """
            {"iceServers": [
              {"urls": ["stun:stun.cloudflare.com:3478"]},
              {"urls": ["turn:turn.cloudflare.com:3478?transport=udp"], "username": "u", "credential": "c"}
            ]}""";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer cloudflare = MockRestServiceServer.bindTo(builder).build();
    private final CloudflareIceAdapter adapter = new CloudflareIceAdapter(builder, relais(true, SECRET));

    @Test
    void should_ask_cloudflare_for_short_lived_credentials() {
        cloudflare.expect(requestTo("https://relais.test/v1/turn/keys/cle/credentials/generate-ice-servers"))
                .andExpect(header("Authorization", "Bearer " + SECRET))
                .andExpect(jsonPath("$.ttl").value(14400))
                .andRespond(withSuccess(REPONSE, MediaType.APPLICATION_JSON));

        AccesIce acces = adapter.creerAcces();

        assertThat(acces.relaisForce()).isTrue();
        assertThat(acces.serveurs()).hasSize(2);
        assertThat(acces.serveurs().getLast().username()).isEqualTo("u");
    }

    @Test
    void should_fail_when_cloudflare_is_down() {
        cloudflare.expect(requestTo(startsWith("https://relais.test")))
                .andRespond(withServerError());

        assertThatThrownBy(adapter::creerAcces).isInstanceOf(RestClientException.class);
    }

    @Test
    void should_refuse_forced_relay_without_key() {
        assertThat(relais(true, "").isRelaisUtilisable()).isFalse();
        assertThat(relais(false, "").isRelaisUtilisable()).isTrue();
        assertThat(relais(true, SECRET).isRelaisUtilisable()).isTrue();
    }

    @Test
    void should_never_print_secret() {
        assertThat(relais(true, SECRET)).asString().doesNotContain(SECRET);
    }

    private static RelaisProperties relais(boolean force, String secret) {
        return new RelaisProperties(force, "cle", secret, "https://relais.test",
                Duration.ofHours(4), Duration.ofSeconds(3), List.of("stun:stun.test"));
    }
}
