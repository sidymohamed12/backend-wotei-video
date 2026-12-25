package sn.wotei.video.shared.infrastructure.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import sn.wotei.video.shared.infrastructure.exception.ProblemDetailWriter;
import tools.jackson.databind.json.JsonMapper;

class RateLimitFilterTest {

    private static final String DEFAULT_PATH = "/api/v1/test";
    private static final String SENSITIVE_PATH = "/api/v1/acces/invites";

    private final RateLimiter rateLimiter = mock(RateLimiter.class);
    private final RateLimitFilter filter = new RateLimitFilter(
            rateLimiter,
            new RateLimitProperties(600, 60, List.of("/api/v1/acces/"), Duration.ofMillis(500)),
            new ProblemDetailWriter(JsonMapper.builder().build()));
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final MockFilterChain chain = new MockFilterChain();

    @Test
    void should_return_429_with_retry_after_when_limit_is_reached() throws Exception {
        when(rateLimiter.consume(anyString(), anyLong()))
                .thenReturn(new RateLimitDecision(false, 0, Duration.ofMillis(1500)));

        filter.doFilter(request(DEFAULT_PATH), response, chain);

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader(HttpHeaders.RETRY_AFTER)).isEqualTo("2");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void should_let_default_route_pass_when_redis_is_down() throws Exception {
        when(rateLimiter.consume(anyString(), anyLong())).thenThrow(new IllegalStateException("Redis arrêté"));

        filter.doFilter(request(DEFAULT_PATH), response, chain);

        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void should_refuse_sensitive_route_when_redis_is_down() throws Exception {
        when(rateLimiter.consume(anyString(), anyLong())).thenThrow(new IllegalStateException("Redis arrêté"));

        filter.doFilter(request(SENSITIVE_PATH), response, chain);

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void should_never_limit_health_probes() throws Exception {
        filter.doFilter(request("/actuator/health/liveness"), response, chain);

        verifyNoInteractions(rateLimiter);
        assertThat(chain.getRequest()).isNotNull();
    }

    private static MockHttpServletRequest request(String path) {
        return new MockHttpServletRequest("GET", path);
    }
}
