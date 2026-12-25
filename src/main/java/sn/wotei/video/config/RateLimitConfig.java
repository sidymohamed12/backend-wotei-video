package sn.wotei.video.config;

import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.lettuce.core.RedisClient;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import sn.wotei.video.shared.infrastructure.ratelimit.RateLimitProperties;
import sn.wotei.video.shared.infrastructure.ratelimit.RateLimiter;
import sn.wotei.video.shared.infrastructure.ratelimit.RedisRateLimiter;

@Configuration
public class RateLimitConfig {

    private static final Duration MAX_BUCKET_AGE = Duration.ofMinutes(2);

    @Bean
    public RateLimiter rateLimiter(LettuceConnectionFactory connectionFactory, RateLimitProperties properties) {
        RedisClient client = (RedisClient) connectionFactory.getRequiredNativeClient();
        ProxyManager<byte[]> buckets = Bucket4jLettuce.casBasedBuilder(client)
                .expirationAfterWrite(
                        ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(MAX_BUCKET_AGE))
                .requestTimeout(properties.delaiRedis())
                .build();
        return new RedisRateLimiter(buckets);
    }
}
