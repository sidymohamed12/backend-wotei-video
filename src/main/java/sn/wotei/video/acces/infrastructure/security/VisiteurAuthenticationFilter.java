package sn.wotei.video.acces.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.filter.OncePerRequestFilter;
import sn.wotei.video.acces.domain.model.Visiteur;
import sn.wotei.video.acces.domain.port.in.ReconnaitreVisiteurUseCase;
import sn.wotei.video.shared.infrastructure.exception.ProblemDetailWriter;

/** Authentifie la requête quand le cookie désigne un visiteur connu. Le nom du principal est son identifiant. */
@Slf4j
@Component
@RequiredArgsConstructor
public class VisiteurAuthenticationFilter extends OncePerRequestFilter {

    private static final String ROLE = "ROLE_VISITEUR";

    private final CookieVisiteur cookie;
    private final ReconnaitreVisiteurUseCase reconnaitreVisiteur;
    private final ProblemDetailWriter problemWriter;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<UUID> visiteurId = cookie.lire(request);
        if (visiteurId.isPresent() && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                reconnaitreVisiteur.reconnaitre(visiteurId.get()).map(Visiteur::id).ifPresent(this::authentifier);
            } catch (DataAccessException | CannotCreateTransactionException exception) {
                log.error("Visiteur non vérifiable, base indisponible", exception);
                problemWriter.write(response, HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_INDISPONIBLE",
                        "Le service est momentanément indisponible.");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private void authentifier(UUID visiteurId) {
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                visiteurId.toString(), null, AuthorityUtils.createAuthorityList(ROLE)));
        SecurityContextHolder.setContext(contexte);
    }
}
