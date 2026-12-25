package sn.wotei.video.config;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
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
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.util.WebUtils;
import sn.wotei.video.shared.infrastructure.exception.SecurityProblemHandler;
import sn.wotei.video.shared.infrastructure.ratelimit.RateLimitFilter;
import sn.wotei.video.shared.infrastructure.web.filter.BrowserNavigationBlockFilter;
import sn.wotei.video.shared.infrastructure.web.filter.OriginCheckFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    public static final String REFRESH_COOKIE_NAME = "refresh_token";

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "TRACE", "OPTIONS");
    private static final String[] PUBLIC_PROBES = {"/actuator/health/liveness", "/actuator/health/readiness"};
    /** Ouvert sans compte. L'origine et le débit sont contrôlés à l'ouverture de la connexion. */
    private static final String RENCONTRE_WEBSOCKET = "/ws/v1";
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
            RateLimitFilter rateLimitFilter) throws Exception {
        // Ces filtres passent après CORS et avant CSRF, dans l'ordre où ils sont ajoutés.
        navigationBlockFilter.ifAvailable(filter -> http.addFilterBefore(filter, CsrfFilter.class));
        return http
                .addFilterBefore(originCheckFilter, CsrfFilter.class)
                .addFilterBefore(rateLimitFilter, CsrfFilter.class)
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.spa()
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
                        .requestMatchers(HttpMethod.GET, RENCONTRE_WEBSOCKET).permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(problemHandler)
                        .accessDeniedHandler(problemHandler))
                .build();
    }

    /** Le CSRF n'existe que si le navigateur joint tout seul une preuve d'identité, donc le cookie. */
    private static boolean isMutatingRequestWithAuthCookie(HttpServletRequest request) {
        boolean mutating = !SAFE_METHODS.contains(request.getMethod());
        return mutating && WebUtils.getCookie(request, REFRESH_COOKIE_NAME) != null;
    }
}
