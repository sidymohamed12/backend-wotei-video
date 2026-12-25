package sn.wotei.video.shared.infrastructure.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import sn.wotei.video.shared.infrastructure.exception.ProblemDetailWriter;

/**
 * Refuse l'ouverture directe d'une URL de l'API dans un navigateur.
 * Ce n'est pas une authentification : un outil hors navigateur peut omettre l'en-tête.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.security.bloquer-navigation-directe", havingValue = "true", matchIfMissing = true)
public class BrowserNavigationBlockFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = "/api/";
    private static final String HEADER_FETCH_MODE = "Sec-Fetch-Mode";
    private static final Set<String> BLOCKED_MODES = Set.of("navigate", "no-cors");

    private final ProblemDetailWriter problemWriter;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String fetchMode = request.getHeader(HEADER_FETCH_MODE);
        if (fetchMode != null && BLOCKED_MODES.contains(fetchMode)) {
            problemWriter.write(response, HttpStatus.FORBIDDEN, "NAVIGATION_DIRECTE_REFUSEE", "Accès refusé.");
            return;
        }
        chain.doFilter(request, response);
    }
}
