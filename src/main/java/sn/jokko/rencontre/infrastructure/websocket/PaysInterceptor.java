package sn.jokko.rencontre.infrastructure.websocket;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import sn.jokko.shared.domain.port.out.LocalisationPort;

/** Retient le pays de la connexion, relu à chaque ouverture. L'adresse IP n'est pas gardée. */
@Component
@RequiredArgsConstructor
public class PaysInterceptor implements HandshakeInterceptor {

    static final String PAYS = "pays";

    private final LocalisationPort localisation;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler handler, Map<String, Object> attributes) {
        String ip = request.getRemoteAddress().getAddress().getHostAddress();
        attributes.put(PAYS, localisation.paysDe(ip));
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler handler, Exception exception) {
        // Rien à faire après l'ouverture.
    }
}
