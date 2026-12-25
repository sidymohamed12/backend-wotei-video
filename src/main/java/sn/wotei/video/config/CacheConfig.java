package sn.wotei.video.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import tools.jackson.databind.jsontype.PolymorphicTypeValidator;

@Configuration
@EnableCaching
public class CacheConfig {

    private static final String KEY_PREFIX = "wotei:cache:";
    private static final String PROJECT_PACKAGE = "sn.wotei.video.";

    /** Toute entrée expire. Seuls les types du projet et du JDK courant peuvent être relus. */
    @Bean
    public RedisCacheConfiguration redisCacheConfiguration(CacheProperties properties) {
        PolymorphicTypeValidator allowedTypes = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType(PROJECT_PACKAGE)
                .allowIfSubType("java.util.")
                .allowIfSubType("java.time.")
                .build();
        GenericJacksonJsonRedisSerializer serializer = GenericJacksonJsonRedisSerializer.builder()
                .enableDefaultTyping(allowedTypes)
                .build();
        return RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith(KEY_PREFIX)
                .entryTtl(properties.ttlDefaut())
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(serializer));
    }
}
