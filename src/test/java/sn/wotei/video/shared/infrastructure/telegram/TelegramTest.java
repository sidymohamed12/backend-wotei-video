package sn.wotei.video.shared.infrastructure.telegram;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TelegramTest {

    private static final String JETON = "123:jeton-secret";
    private static final String URL = "https://telegram.test";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer telegram = MockRestServiceServer.bindTo(builder).build();
    private final TelegramAdapter adapter = new TelegramAdapter(builder, proprietes(true, JETON));

    @Test
    void should_send_message_to_admin() {
        telegram.expect(requestTo(URL + "/bot" + JETON + "/sendMessage"))
                .andExpect(jsonPath("$.chat_id").value("42"))
                .andExpect(jsonPath("$.text").value("bonjour"))
                .andRespond(withSuccess("{\"ok\": true}", MediaType.APPLICATION_JSON));

        adapter.envoyer("bonjour");

        telegram.verify();
    }

    @Test
    void should_never_reveal_token_when_telegram_refuses() {
        telegram.expect(requestTo(URL + "/bot" + JETON + "/sendMessage")).andRespond(withUnauthorizedRequest());

        Throwable erreur = catchThrowable(() -> adapter.envoyer("bonjour"));

        assertThat(erreur).isInstanceOf(DataAccessResourceFailureException.class).hasNoCause();
        assertThat(erreur.getMessage()).doesNotContain(JETON);
    }

    @Test
    void should_require_robot_when_mandatory() {
        assertThat(proprietes(true, "").isUtilisable()).isFalse();
        assertThat(proprietes(false, "").isUtilisable()).isTrue();
        assertThat(proprietes(true, JETON).toString()).doesNotContain(JETON);
    }

    @Test
    void should_choose_console_without_robot() {
        TelegramConfig config = new TelegramConfig();

        assertThat(config.messageAdmin(proprietes(true, JETON))).isInstanceOf(TelegramAdapter.class);
        assertThatCode(() -> config.messageAdmin(proprietes(false, "")).envoyer("bonjour")).doesNotThrowAnyException();
    }

    private static TelegramProperties proprietes(boolean obligatoire, String jeton) {
        return new TelegramProperties(obligatoire, jeton, "42", URL, Duration.ofSeconds(3));
    }
}
