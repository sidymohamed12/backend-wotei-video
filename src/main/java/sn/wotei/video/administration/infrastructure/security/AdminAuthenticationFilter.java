package sn.wotei.video.administration.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import sn.wotei.video.administration.domain.port.in.ConnexionAdminUseCase;
import sn.wotei.video.shared.infrastructure.exception.ProblemDetailWriter;

/** Reconnaît l'administrateur, sur ses seules routes. Il passe avant le filtre des visiteurs. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAuthenticationFilter extends OncePerRequestFilter {

    private final CookieAdmin cookie;
    private final ConnexionAdminUseCase connexion;
    private final ProblemDetailWriter problemWriter;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(CookieAdmin.CHEMIN + "/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<String> jeton = cookie.lire(request);
        try {
            if (jeton.isPresent() && connexion.estOuverte(jeton.get())) {
                authentifier();
            }
        } catch (DataAccessException exception) {
            log.error("Session d'administration non vérifiable", exception);
            problemWriter.write(response, HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_INDISPONIBLE",
                    "Le service est momentanément indisponible.");
            return;
        }
        chain.doFilter(request, response);
    }

    private static void authentifier() {
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                CookieAdmin.NOM, null, AuthorityUtils.createAuthorityList("ROLE_ADMIN")));
        SecurityContextHolder.setContext(contexte);
    }
}
