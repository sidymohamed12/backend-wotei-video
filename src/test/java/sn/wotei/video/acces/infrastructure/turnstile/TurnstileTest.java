package sn.wotei.video.acces.infrastructure.turnstile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

class TurnstileTest {

    private static final String URL = "https://turnstile.test/siteverify";
    private static final String SECRET = "secret-de-test";
    private static final String REFUS = "{\"success\": false, \"error-codes\": [\"invalid-input-response\"]}";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer cloudflare = MockRestServiceServer.bindTo(builder).build();
    private final TurnstileAdapter adapter = new TurnstileAdapter(builder, proprietes(true, SECRET));

    @Test
    void should_accept_human() {
        cloudflare.expect(requestTo(URL))
                .andExpect(jsonPath("$.secret").value(SECRET))
                .andExpect(jsonPath("$.response").value("jeton"))
                .andRespond(withSuccess("{\"success\": true}", MediaType.APPLICATION_JSON));

        assertThat(adapter.estHumain("jeton")).isTrue();
    }

    @Test
    void should_refuse_invalid_token() {
        repondre(withSuccess(REFUS, MediaType.APPLICATION_JSON));

        assertThat(adapter.estHumain("faux")).isFalse();
    }

    @Test
    void should_refuse_when_cloudflare_answers_400() {
        repondre(withBadRequest().body(REFUS).contentType(MediaType.APPLICATION_JSON));

        assertThat(adapter.estHumain("faux")).isFalse();
    }

    @Test
    void should_refuse_missing_token_without_calling_cloudflare() {
        assertThat(adapter.estHumain(null)).isFalse();
        assertThat(adapter.estHumain(" ")).isFalse();
    }

    @Test
    void should_not_let_anyone_in_when_cloudflare_is_down() {
        repondre(withServerError());

        assertThatThrownBy(() -> adapter.estHumain("jeton")).isInstanceOf(DataAccessResourceFailureException.class);
    }

    @Test
    void should_require_keys_when_mandatory() {
        assertThat(proprietes(true, "").isUtilisable()).isFalse();
        assertThat(proprietes(false, "").isUtilisable()).isTrue();
        assertThat(proprietes(true, SECRET)).asString().doesNotContain(SECRET);
    }

    private void repondre(ResponseCreator reponse) {
        cloudflare.expect(requestTo(URL)).andRespond(reponse);
    }

    private static TurnstileProperties proprietes(boolean obligatoire, String secret) {
        return new TurnstileProperties(obligatoire, "cle", secret, URL, Duration.ofSeconds(3));
    }
}
