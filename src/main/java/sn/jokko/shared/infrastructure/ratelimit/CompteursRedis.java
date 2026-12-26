package sn.jokko.shared.infrastructure.ratelimit;

import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.lettuce.core.RedisClient;
import java.time.Duration;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

/**
 * Les compteurs du client Redis en service. Spring crée un nouveau client quand il relance la connexion :
 * garder l'ancien, fermé, ferait échouer toutes les limites.
 */
@RequiredArgsConstructor
public class CompteursRedis implements Supplier<ProxyManager<byte[]>> {

    private static final Duration MAX_BUCKET_AGE = Duration.ofMinutes(2);

    private final LettuceConnectionFactory connectionFactory;
    private final Duration delai;

    private RedisClient client;
    private ProxyManager<byte[]> compteurs;

    @Override
    public synchronized ProxyManager<byte[]> get() {
        RedisClient enService = (RedisClient) connectionFactory.getRequiredNativeClient();
        if (compteurs == null || enService != client) {
            compteurs = Bucket4jLettuce.casBasedBuilder(enService)
                    .expirationAfterWrite(
                            ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(MAX_BUCKET_AGE))
                    .requestTimeout(delai)
                    .build();
            client = enService;
        }
        return compteurs;
    }
}
