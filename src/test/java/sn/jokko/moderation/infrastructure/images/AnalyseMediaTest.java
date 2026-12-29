package sn.jokko.moderation.infrastructure.images;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import sn.jokko.moderation.domain.exception.ImageInvalideException;
import sn.jokko.moderation.infrastructure.config.ImagesProperties;
import sn.jokko.shared.domain.exception.IndisponibleException;

class AnalyseMediaTest {

    private static final String URL = "http://analyse.test";
    private static final String JETON = "jeton-secret";
    private static final byte[] IMAGE = {1, 2, 3};
    private static final ImagesProperties PROPERTIES =
            new ImagesProperties(URL, "", JETON, Duration.ofSeconds(2), 0.5, 0.9, 2, 30);

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer python = MockRestServiceServer.bindTo(builder).build();
    private final AnalyseMediaAdapter adapter = new AnalyseMediaAdapter(builder, URL, JETON);

    @Test
    void should_send_image_with_token_and_read_score() {
        python.expect(requestTo(URL + "/v1/images/analyses"))
                .andExpect(header("X-Service-Token", JETON))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(IMAGE))
                .andRespond(withSuccess("{\"modele\": \"m\", \"scores\": {\"nudite\": 0.97}, \"dureeMs\": 40}",
                        MediaType.APPLICATION_JSON));

        assertThat(adapter.noterNudite(IMAGE)).isEqualTo(0.97);
    }

    @Test
    void should_say_image_is_invalid_when_unreadable() {
        repondre(withStatus(HttpStatus.UNPROCESSABLE_CONTENT));

        assertThatThrownBy(() -> adapter.noterNudite(IMAGE)).isInstanceOf(ImageInvalideException.class);
    }

    @Test
    void should_never_invent_a_score_when_service_fails() {
        for (ResponseCreator panne : new ResponseCreator[] {
            withServerError(), withStatus(HttpStatus.UNAUTHORIZED), withSuccess("{}", MediaType.APPLICATION_JSON)}) {
            python.reset();
            repondre(panne);

            assertThatThrownBy(() -> adapter.noterNudite(IMAGE))
                    .isInstanceOf(IndisponibleException.class);
        }
    }

    @Test
    void should_tell_overload_from_failure() {
        repondre(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> adapter.noterNudite(IMAGE)).isInstanceOf(AnalyseSurchargeeException.class);
    }

    @Test
    void should_hide_token_in_logs() {
        assertThat(PROPERTIES.toString()).doesNotContain(JETON);
    }

    private void repondre(ResponseCreator reponse) {
        python.expect(requestTo(URL + "/v1/images/analyses")).andRespond(reponse);
    }
}
