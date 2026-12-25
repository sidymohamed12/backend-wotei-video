package sn.wotei.video.shared.infrastructure.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SecurityProblemHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final String API_PREFIX = "/api/";
    private static final String WEBSOCKET_PREFIX = "/ws/";

    private final ProblemDetailWriter writer;

    /** Hors de l'API, s'authentifier ne donnerait accès à rien : la réponse est un refus simple. */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        String path = request.getRequestURI();
        if (path.startsWith(API_PREFIX) || path.startsWith(WEBSOCKET_PREFIX)) {
            writer.write(response, HttpStatus.UNAUTHORIZED, "NON_AUTHENTIFIE", "Authentification requise.");
            return;
        }
        writeForbidden(response);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
            throws IOException {
        writeForbidden(response);
    }

    private void writeForbidden(HttpServletResponse response) throws IOException {
        writer.write(response, HttpStatus.FORBIDDEN, "ACCES_REFUSE", "Accès refusé.");
    }
}
