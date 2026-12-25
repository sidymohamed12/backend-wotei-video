package sn.wotei.video.shared.infrastructure.ratelimit;

import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

/** Compteurs partagés dans Redis, donc communs à toutes les instances. */
@RequiredArgsConstructor
public class RedisRateLimiter implements RateLimiter {

    private static final String KEY_PREFIX = "wotei:rate-limit:";
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final ProxyManager<byte[]> buckets;

    @Override
    public RateLimitDecision consume(String key, long permitsPerMinute) {
        BucketConfiguration configuration = BucketConfiguration.builder()
                .addLimit(limit -> limit.capacity(permitsPerMinute).refillGreedy(permitsPerMinute, WINDOW))
                .build();
        ConsumptionProbe probe = buckets.builder()
                .build((KEY_PREFIX + key).getBytes(StandardCharsets.UTF_8), () -> configuration)
                .tryConsumeAndReturnRemaining(1);
        return new RateLimitDecision(
                probe.isConsumed(), probe.getRemainingTokens(), Duration.ofNanos(probe.getNanosToWaitForRefill()));
    }
}
