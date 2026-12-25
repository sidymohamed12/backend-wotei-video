package sn.wotei.video.rencontre.infrastructure.redis;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import sn.wotei.video.rencontre.domain.port.out.ConversationPort;
import sn.wotei.video.rencontre.infrastructure.config.RencontreProperties;
import sn.wotei.video.shared.domain.model.MessageChat;

/** Derniers messages d'une rencontre. Chaque élément vaut heure|auteur|texte. */
@Component
@RequiredArgsConstructor
public class RedisConversationAdapter implements ConversationPort {

    private static final String CLE = "wotei:chat:";
    private static final String SEPARATEUR = "|";
    private static final int PARTIES = 3;
    private static final int MESSAGES_MAX = 100;

    private final StringRedisTemplate redis;
    private final RencontreProperties properties;

    @Override
    public void ajouter(UUID rencontreId, MessageChat message) {
        String cle = CLE + rencontreId;
        redis.opsForList().rightPush(cle, String.join(SEPARATEUR,
                String.valueOf(message.envoyeLe().toEpochMilli()), message.auteurId().toString(), message.texte()));
        redis.opsForList().trim(cle, -MESSAGES_MAX, -1);
        redis.expire(cle, properties.dureeChat());
    }

    @Override
    public List<MessageChat> lire(UUID rencontreId) {
        return redis.opsForList().range(CLE + rencontreId, 0, -1).stream()
                .map(RedisConversationAdapter::message)
                .toList();
    }

    private static MessageChat message(String valeur) {
        String[] parties = valeur.split("\\|", PARTIES);
        return new MessageChat(
                UUID.fromString(parties[1]), parties[2], Instant.ofEpochMilli(Long.parseLong(parties[0])));
    }
}
