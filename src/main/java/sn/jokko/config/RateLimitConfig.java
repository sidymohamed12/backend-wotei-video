package sn.jokko.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import sn.jokko.shared.infrastructure.ratelimit.CompteursRedis;
import sn.jokko.shared.infrastructure.ratelimit.RateLimitProperties;
import sn.jokko.shared.infrastructure.ratelimit.RateLimiter;
import sn.jokko.shared.infrastructure.ratelimit.RedisRateLimiter;

@Configuration
public class RateLimitConfig {

    @Bean
    public RateLimiter rateLimiter(LettuceConnectionFactory connectionFactory, RateLimitProperties properties) {
        return new RedisRateLimiter(new CompteursRedis(connectionFactory, properties.delaiRedis()));
    }
}
