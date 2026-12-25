package sn.wotei.video.shared.infrastructure.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import sn.wotei.video.config.CorsProperties;
import sn.wotei.video.shared.infrastructure.exception.ProblemDetailWriter;

/** Couche anti-CSRF supplémentaire : une requête modifiante doit venir d'une origine connue. */
@Component
@RequiredArgsConstructor
public class OriginCheckFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = "/api/";
    private static final String HEADER_FETCH_SITE = "Sec-Fetch-Site";
    private static final String SAME_ORIGIN = "same-origin";
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "TRACE", "OPTIONS");

    private final CorsProperties corsProperties;
    private final ProblemDetailWriter problemWriter;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return SAFE_METHODS.contains(request.getMethod()) || !request.getRequestURI().startsWith(API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!isTrusted(request)) {
            problemWriter.write(response, HttpStatus.FORBIDDEN, "ORIGINE_REFUSEE", "Accès refusé.");
            return;
        }
        chain.doFilter(request, response);
    }

    /** Sans aucun des deux en-têtes, l'appel ne vient pas d'un navigateur : il est accepté. */
    private boolean isTrusted(HttpServletRequest request) {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin != null) {
            return corsProperties.allowedOrigins().contains(origin);
        }
        String fetchSite = request.getHeader(HEADER_FETCH_SITE);
        return fetchSite == null || SAME_ORIGIN.equals(fetchSite);
    }
}
