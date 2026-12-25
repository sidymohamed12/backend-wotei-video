package sn.wotei.video.rencontre.infrastructure.websocket;

import io.github.bucket4j.Bucket;
import java.time.Duration;

/** Limites propres à une connexion, en mémoire : elles disparaissent avec elle. */
public class LimitesConnexion {

    private static final Duration SECONDE = Duration.ofSeconds(1);

    /** Marge large : WebRTC envoie ses candidats réseau par rafales. */
    private final Bucket messages = creer(80, 20);
    private final Bucket chat = creer(3, 1);
    private final Bucket entrees = creer(5, 1);
    private final Bucket relais = creer(3, 1);

    public boolean accepteMessage() {
        return messages.tryConsume(1);
    }

    public boolean accepte(String type) {
        return switch (type) {
            case "chat.message" -> chat.tryConsume(1);
            case "file.rejoindre", "session.reprendre" -> entrees.tryConsume(1);
            case "rtc.serveurs-ice" -> relais.tryConsume(1);
            default -> true;
        };
    }

    private static Bucket creer(long capacite, long parSeconde) {
        return Bucket.builder()
                .addLimit(limite -> limite.capacity(capacite).refillGreedy(parSeconde, SECONDE))
                .build();
    }
}
