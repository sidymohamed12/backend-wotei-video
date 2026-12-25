package sn.wotei.video.shared.infrastructure.ratelimit;

import java.time.Duration;

public record RateLimitDecision(boolean allowed, long remaining, Duration retryAfter) {
}
