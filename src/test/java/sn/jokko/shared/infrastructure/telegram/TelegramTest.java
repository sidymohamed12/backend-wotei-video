package sn.jokko.shared.infrastructure.telegram;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import sn.jokko.shared.domain.port.out.MessageAdminPort;

class TelegramTest {

    private static final String JETON = "123:jeton-secret";
    private static final String PRIVEE = "42";
    private static final String GROUPE = "-10042";
    private static final String TEXTE = "bonjour";
    private static final String URL = "https://telegram.test";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer telegram = MockRestServiceServer.bindTo(builder).build();
    private final TelegramAdapter adapter = new TelegramAdapter(builder, proprietes(true, JETON));

    @Test
    void should_send_private_message_to_admin_only() {
        attendreMessagePour(PRIVEE);

        adapter.envoyerEnPrive(TEXTE);

        telegram.verify();
    }

    @Test
    void should_send_alert_to_group() {
        attendreMessagePour(GROUPE);

        adapter.envoyerAlerte(TEXTE);

        telegram.verify();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void should_send_alert_to_admin_without_group(String groupe) {
        attendreMessagePour(PRIVEE);

        new TelegramAdapter(builder, proprietes(true, JETON, groupe)).envoyerAlerte(TEXTE);

        telegram.verify();
    }

    @Test
    void should_never_reveal_token_when_telegram_refuses() {
        telegram.expect(requestTo(URL + "/bot" + JETON + "/sendMessage")).andRespond(withUnauthorizedRequest());

        Throwable erreur = catchThrowable(() -> adapter.envoyerEnPrive(TEXTE));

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
        MessageAdminPort console = config.messageAdmin(proprietes(false, ""));
        assertThat(console).isInstanceOf(MessageAdminConsole.class);
        assertThatCode(() -> console.envoyerEnPrive(TEXTE)).doesNotThrowAnyException();
        assertThatCode(() -> console.envoyerAlerte(TEXTE)).doesNotThrowAnyException();
    }

    private void attendreMessagePour(String discussion) {
        telegram.expect(requestTo(URL + "/bot" + JETON + "/sendMessage"))
                .andExpect(jsonPath("$.chat_id").value(discussion))
                .andExpect(jsonPath("$.text").value(TEXTE))
                .andRespond(withSuccess("{\"ok\": true}", MediaType.APPLICATION_JSON));
    }

    private static TelegramProperties proprietes(boolean obligatoire, String jeton) {
        return proprietes(obligatoire, jeton, GROUPE);
    }

    private static TelegramProperties proprietes(boolean obligatoire, String jeton, String groupe) {
        return new TelegramProperties(obligatoire, jeton, PRIVEE, groupe, URL, Duration.ofSeconds(3));
    }
}
