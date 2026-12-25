package sn.wotei.video.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import sn.wotei.video.support.IntegrationTest;

@IntegrationTest
class CacheConfigTest {

    private static final String CACHE = "test";
    private static final String KEY = "cle";
    private static final Sample SAMPLE =
            new Sample("Awa", Instant.parse("2026-12-25T10:00:00Z"), List.of("fr", "wo"));

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private StringRedisTemplate redis;

    @Test
    void should_read_back_the_same_record() {
        Cache cache = cacheManager.getCache(CACHE);

        cache.put(KEY, SAMPLE);

        assertThat(cache.get(KEY, Sample.class)).isEqualTo(SAMPLE);
    }

    @Test
    void should_always_expire_entries() {
        cacheManager.getCache(CACHE).put(KEY, SAMPLE);

        Long ttlInSeconds = redis.getExpire("wotei:cache:" + CACHE + "::" + KEY);

        assertThat(ttlInSeconds).isBetween(1L, 600L);
    }

    public record Sample(String nom, Instant date, List<String> langues) {
    }
}
