package sn.jokko.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class CorsConfig {

    private static final String API_PATTERN = "/api/**";

    @Bean
    public CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // La première règle qui convient est gardée : l'administration avant le reste.
        source.registerCorsConfiguration(
                CorsProperties.CHEMINS_ADMIN, configuration(properties, List.of(properties.origineAdmin())));
        source.registerCorsConfiguration(API_PATTERN, configuration(properties, properties.allowedOrigins()));
        return source;
    }

    private static CorsConfiguration configuration(CorsProperties properties, List<String> origines) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origines);
        configuration.setAllowedMethods(properties.allowedMethods());
        configuration.setAllowedHeaders(properties.allowedHeaders());
        configuration.setExposedHeaders(properties.exposedHeaders());
        configuration.setAllowCredentials(properties.allowCredentials());
        configuration.setMaxAge(properties.maxAgeSeconds());
        return configuration;
    }
}
