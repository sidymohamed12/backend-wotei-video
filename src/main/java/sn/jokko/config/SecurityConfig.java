package sn.jokko.config;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.util.WebUtils;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.acces.infrastructure.security.VisiteurAuthenticationFilter;
import sn.jokko.acces.infrastructure.web.controller.AccesController;
import sn.jokko.administration.infrastructure.security.AdminAuthenticationFilter;
import sn.jokko.administration.infrastructure.security.CookieAdmin;
import sn.jokko.administration.infrastructure.web.controller.ConnexionAdminController;
import sn.jokko.rencontre.infrastructure.web.controller.StatistiquesController;
import sn.jokko.shared.infrastructure.exception.SecurityProblemHandler;
import sn.jokko.shared.infrastructure.ratelimit.RateLimitFilter;
import sn.jokko.shared.infrastructure.web.filter.BrowserNavigationBlockFilter;
import sn.jokko.shared.infrastructure.web.filter.OriginCheckFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "TRACE", "OPTIONS");
    private static final String[] PUBLIC_PROBES = {"/actuator/health/liveness", "/actuator/health/readiness"};
    private static final String WEBSOCKET = "/ws/**";
    private static final String[] API_DOCUMENTATION = {"/", "/swagger-ui/**", "/v3/api-docs/**"};
    private static final String API_CSP = "default-src 'none'; frame-ancestors 'none'";

    /** Swagger n'a sa chaîne publique qu'en développement. Ailleurs, ces chemins sont refusés. */
    @Bean
    @Order(1)
    public SecurityFilterChain documentationSecurity(
            HttpSecurity http, Environment environment, SecurityProblemHandler problemHandler) throws Exception {
        boolean dev = environment.acceptsProfiles(Profiles.of("dev & !prod"));
        return http
                .securityMatcher(API_DOCUMENTATION)
                .authorizeHttpRequests(requests -> {
                    if (dev) {
                        requests.requestMatchers(HttpMethod.GET).permitAll();
                    }
                    requests.anyRequest().denyAll();
                })
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(problemHandler)
                        .accessDeniedHandler(problemHandler))
                .build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain apiSecurity(
            HttpSecurity http,
            SecurityProblemHandler problemHandler,
            ObjectProvider<BrowserNavigationBlockFilter> navigationBlockFilter,
            OriginCheckFilter originCheckFilter,
            RateLimitFilter rateLimitFilter,
            VisiteurAuthenticationFilter visiteurFilter,
            AdminAuthenticationFilter adminFilter,
            @Value("${app.security.cookie-domaine}") String cookieDomaine) throws Exception {
        // Ces filtres passent après CORS et avant CSRF, dans l'ordre où ils sont ajoutés.
        navigationBlockFilter.ifAvailable(filter -> http.addFilterBefore(filter, CsrfFilter.class));
        return http
                .addFilterBefore(originCheckFilter, CsrfFilter.class)
                .addFilterBefore(rateLimitFilter, CsrfFilter.class)
                .addFilterBefore(adminFilter, AnonymousAuthenticationFilter.class)
                .addFilterBefore(visiteurFilter, AnonymousAuthenticationFilter.class)
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.spa()
                        .csrfTokenRepository(csrfTokenRepository(cookieDomaine))
                        .requireCsrfProtectionMatcher(SecurityConfig::isMutatingRequestWithAuthCookie))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(API_CSP))
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER)))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.GET, PUBLIC_PROBES).permitAll()
                        .requestMatchers(HttpMethod.GET, AccesController.BASE_PATH,
                                StatistiquesController.BASE_PATH + StatistiquesController.EN_LIGNE).permitAll()
                        .requestMatchers(HttpMethod.POST, AccesController.BASE_PATH + AccesController.VISITEURS)
                        .permitAll()
                        .requestMatchers(HttpMethod.DELETE, AccesController.BASE_PATH + AccesController.MOI)
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, ConnexionAdminController.BASE_PATH,
                                ConnexionAdminController.BASE_PATH + ConnexionAdminController.CODES).permitAll()
                        .requestMatchers(CookieAdmin.CHEMIN + "/**").hasRole("ADMIN")
                        .requestMatchers("/api/**", WEBSOCKET).authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(problemHandler)
                        .accessDeniedHandler(problemHandler))
                .build();
    }

    /** Le front est sur un autre sous-domaine : il doit pouvoir lire ce jeton pour le renvoyer en en-tête. */
    private static CookieCsrfTokenRepository csrfTokenRepository(String domaine) {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> {
            cookie.sameSite("Strict");
            if (!domaine.isBlank()) {
                cookie.domain(domaine);
            }
        });
        return repository;
    }

    /** Le CSRF n'existe que si le navigateur joint tout seul une preuve d'identité, donc le cookie. */
    private static boolean isMutatingRequestWithAuthCookie(HttpServletRequest request) {
        boolean mutating = !SAFE_METHODS.contains(request.getMethod());
        return mutating && (WebUtils.getCookie(request, CookieVisiteur.NOM) != null
                || WebUtils.getCookie(request, CookieAdmin.NOM) != null);
    }
}
