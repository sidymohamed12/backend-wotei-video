package sn.jokko.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;
import sn.jokko.acces.infrastructure.security.VisiteurAuthenticationFilter;
import sn.jokko.administration.infrastructure.security.AdminAuthenticationFilter;
import sn.jokko.shared.infrastructure.ratelimit.RateLimitFilter;
import sn.jokko.shared.infrastructure.web.filter.BrowserNavigationBlockFilter;
import sn.jokko.shared.infrastructure.web.filter.OriginCheckFilter;

/** Ces filtres vivent dans la chaîne Spring Security : le serveur ne doit pas les lancer avant elle, donc avant CORS. */
@Configuration
public class SecurityFilterRegistrationConfig {

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitRegistration(RateLimitFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<VisiteurAuthenticationFilter> visiteurRegistration(
            VisiteurAuthenticationFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<AdminAuthenticationFilter> adminRegistration(AdminAuthenticationFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<OriginCheckFilter> originCheckRegistration(OriginCheckFilter filter) {
        return disabled(filter);
    }

    @Bean
    @ConditionalOnBean(BrowserNavigationBlockFilter.class)
    public FilterRegistrationBean<BrowserNavigationBlockFilter> navigationBlockRegistration(
            BrowserNavigationBlockFilter filter) {
        return disabled(filter);
    }

    private static <F extends OncePerRequestFilter> FilterRegistrationBean<F> disabled(F filter) {
        FilterRegistrationBean<F> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
