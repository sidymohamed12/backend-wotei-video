package sn.jokko.moderation.infrastructure.images;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.jokko.moderation.domain.port.out.DebitImagesPort;
import sn.jokko.moderation.infrastructure.config.ImagesProperties;
import sn.jokko.shared.infrastructure.ratelimit.RateLimiter;

@Component
@RequiredArgsConstructor
public class DebitImagesAdapter implements DebitImagesPort {

    private final RateLimiter limiteur;
    private final ImagesProperties properties;

    @Override
    public boolean accepter(UUID visiteurId) {
        return limiteur.consume("images:" + visiteurId, properties.parMinute()).allowed();
    }
}
