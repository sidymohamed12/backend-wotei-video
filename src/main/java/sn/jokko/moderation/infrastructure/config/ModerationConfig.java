package sn.jokko.moderation.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.jokko.moderation.domain.service.PolitiqueSanction;
import sn.jokko.moderation.domain.service.ReglesModeration;

@Configuration
public class ModerationConfig {

    @Bean
    public PolitiqueSanction politiqueSanction(ModerationProperties properties) {
        return new PolitiqueSanction(new ReglesModeration(
                properties.delaiSignalement(),
                properties.seuilRapporteurs(),
                properties.fenetre(),
                properties.memoire(),
                properties.durees()));
    }
}
