package sn.jokko.rencontre.infrastructure.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import sn.jokko.config.CorsProperties;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    public static final String CHEMIN = "/ws/v1";

    private final RencontreWebSocketHandler handler;
    private final LimiteOuvertureInterceptor limiteOuverture;
    private final AdresseInterceptor adresse;
    private final PaysInterceptor pays;
    private final CorsProperties corsProperties;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, CHEMIN)
                .addInterceptors(limiteOuverture, adresse, pays)
                .setAllowedOrigins(corsProperties.allowedOrigins().toArray(String[]::new));
    }
}
