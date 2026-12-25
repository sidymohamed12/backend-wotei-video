package sn.wotei.video.shared.infrastructure.web.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

    private static final String VALID_ID = "client-12345678";

    private final RequestIdFilter filter = new RequestIdFilter();
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void should_keep_valid_id_during_request_only() throws Exception {
        AtomicReference<String> seen = new AtomicReference<>();
        request.addHeader(RequestIdFilter.HEADER_REQUEST_ID, VALID_ID);

        filter.doFilter(request, response, (req, res) -> seen.set(MDC.get(RequestIdFilter.MDC_REQUEST_ID)));

        assertThat(seen.get()).isEqualTo(VALID_ID);
        assertThat(response.getHeader(RequestIdFilter.HEADER_REQUEST_ID)).isEqualTo(VALID_ID);
        assertThat(MDC.get(RequestIdFilter.MDC_REQUEST_ID)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"court", "ligne\nERROR fausse alerte", "<script>alert(1)</script>"})
    void should_replace_unsafe_id(String received) throws Exception {
        request.addHeader(RequestIdFilter.HEADER_REQUEST_ID, received);

        filter.doFilter(request, response, (req, res) -> { });

        assertThat(response.getHeader(RequestIdFilter.HEADER_REQUEST_ID)).isNotEqualTo(received).hasSize(36);
    }
}
