package sn.jokko.rencontre.infrastructure.websocket;

import java.net.InetAddress;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import sn.jokko.shared.domain.port.out.AdresseVisiteurPort;

/** Retient l'empreinte de l'adresse IP avant l'ouverture : la suspension est vérifiée juste après. */
@Component
@RequiredArgsConstructor
public class AdresseInterceptor implements HandshakeInterceptor {

    private final AdresseVisiteurPort adresses;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler handler, Map<String, Object> attributes) {
        InetAddress adresse = request.getRemoteAddress().getAddress();
        adresses.retenir(UUID.fromString(request.getPrincipal().getName()), adresse);
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler handler, Exception exception) {
        // Rien à faire après l'ouverture.
    }
}
