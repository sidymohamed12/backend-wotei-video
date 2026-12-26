package sn.jokko.shared.infrastructure.ratelimit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.ProbeController;

@IntegrationTest
@TestPropertySource(properties = {"app.rate-limit.defaut-par-minute=2", "app.rate-limit.sensible-par-minute=1"})
class RateLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LettuceConnectionFactory connexionRedis;

    @Test
    void should_limit_each_ip_separately_even_before_authentication() throws Exception {
        mockMvc.perform(call(ProbeController.PATH, "10.0.0.1"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(RateLimitFilter.HEADER_REMAINING, "1"));
        mockMvc.perform(call(ProbeController.PATH, "10.0.0.1")).andExpect(status().isUnauthorized());
        mockMvc.perform(call(ProbeController.PATH, "10.0.0.1"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.code").value("TROP_DE_REQUETES"));
        mockMvc.perform(call(ProbeController.PATH, "10.0.0.2")).andExpect(status().isUnauthorized());
    }

    @Test
    void should_apply_stricter_limit_on_sensitive_routes() throws Exception {
        mockMvc.perform(call(ProbeController.SENSITIVE_PATH, "10.0.0.3")).andExpect(status().isUnauthorized());
        mockMvc.perform(call(ProbeController.SENSITIVE_PATH, "10.0.0.3")).andExpect(status().isTooManyRequests());
    }

    /** Spring arrête puis relance la connexion quand un contexte de test ressert : l'ordre des tests n'est pas garanti. */
    @Test
    void should_still_answer_after_redis_connection_restarts() throws Exception {
        mockMvc.perform(call(ProbeController.SENSITIVE_PATH, "10.0.0.4")).andExpect(status().isUnauthorized());

        connexionRedis.stop();
        connexionRedis.start();

        mockMvc.perform(call(ProbeController.SENSITIVE_PATH, "10.0.0.5")).andExpect(status().isUnauthorized());
        mockMvc.perform(call(ProbeController.SENSITIVE_PATH, "10.0.0.4")).andExpect(status().isTooManyRequests());
    }

    private static MockHttpServletRequestBuilder call(String path, String ip) {
        return get(path).with(request -> {
            request.setRemoteAddr(ip);
            return request;
        });
    }
}
