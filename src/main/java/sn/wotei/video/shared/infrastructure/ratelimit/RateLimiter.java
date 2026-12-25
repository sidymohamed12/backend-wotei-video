package sn.wotei.video.shared.infrastructure.ratelimit;

/** Compte les requêtes d'une clé et dit si la suivante est permise. */
public interface RateLimiter {

    RateLimitDecision consume(String key, long permitsPerMinute);
}
