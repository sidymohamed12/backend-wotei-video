package sn.wotei.video.rencontre.infrastructure.websocket;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import sn.wotei.video.shared.infrastructure.ratelimit.RateLimitProperties;
import sn.wotei.video.shared.infrastructure.ratelimit.RateLimiter;

/** Limite les ouvertures par IP. Sans Redis, l'appariement est impossible : l'ouverture est refusée. */
@Slf4j
@Component
@RequiredArgsConstructor
public class LimiteOuvertureInterceptor implements HandshakeInterceptor {

    private final RateLimiter rateLimiter;
    private final RateLimitProperties properties;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler handler, Map<String, Object> attributes) {
        String ip = request.getRemoteAddress().getAddress().getHostAddress();
        try {
            if (rateLimiter.consume("ws:" + ip, properties.sensibleParMinute()).allowed()) {
                return true;
            }
            response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        } catch (RuntimeException exception) {
            log.error("Limitation des ouvertures indisponible", exception);
            response.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        }
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler handler, Exception exception) {
        // Rien à faire après l'ouverture.
    }
}
