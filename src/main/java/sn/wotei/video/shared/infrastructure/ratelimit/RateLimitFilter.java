package sn.wotei.video.shared.infrastructure.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import sn.wotei.video.shared.infrastructure.exception.ProblemDetailWriter;

/**
 * Limite les requêtes par IP, avant l'authentification, pour couvrir aussi les routes publiques.
 * Les limites par visiteur s'ajouteront avec la feature acces.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    public static final String HEADER_REMAINING = "X-RateLimit-Remaining";

    private static final String API_PREFIX = "/api/";

    private final RateLimiter rateLimiter;
    private final RateLimitProperties properties;
    private final ProblemDetailWriter problemWriter;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean sensitive = properties.isSensitive(request.getRequestURI());
        Optional<RateLimitDecision> decision = consume(request.getRemoteAddr(), sensitive);
        if (decision.isEmpty() && sensitive) {
            problemWriter.write(response, HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_INDISPONIBLE",
                    "Le service est momentanément indisponible.");
            return;
        }
        if (decision.isPresent() && !decision.get().allowed()) {
            reject(response, decision.get());
            return;
        }
        decision.ifPresent(allowed -> response.setHeader(HEADER_REMAINING, String.valueOf(allowed.remaining())));
        chain.doFilter(request, response);
    }

    /** Vide si Redis ne répond pas : une route sensible est alors refusée, les autres passent. */
    private Optional<RateLimitDecision> consume(String clientIp, boolean sensitive) {
        String category = sensitive ? "sensible" : "defaut";
        long permits = sensitive ? properties.sensibleParMinute() : properties.defautParMinute();
        try {
            return Optional.of(rateLimiter.consume(category + ":" + clientIp, permits));
        } catch (RuntimeException exception) {
            log.error("Limitation de débit indisponible, catégorie {}", category, exception);
            return Optional.empty();
        }
    }

    private void reject(HttpServletResponse response, RateLimitDecision decision) throws IOException {
        log.warn("Limite de débit dépassée");
        response.setHeader(HEADER_REMAINING, "0");
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(decision.retryAfter().toSeconds() + 1));
        problemWriter.write(response, HttpStatus.TOO_MANY_REQUESTS, "TROP_DE_REQUETES",
                "Trop de requêtes, réessayez plus tard.");
    }
}
