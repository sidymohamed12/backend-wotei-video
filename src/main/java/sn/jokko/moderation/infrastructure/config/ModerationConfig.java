package sn.jokko.moderation.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.jokko.moderation.domain.service.PolitiqueSanction;
import sn.jokko.moderation.domain.service.ReglesImages;
import sn.jokko.moderation.domain.service.ReglesModeration;
import sn.jokko.moderation.domain.service.ReglesPreuves;

@Configuration
public class ModerationConfig {

    @Bean
    public ReglesPreuves reglesPreuves(ModerationProperties properties) {
        return new ReglesPreuves(properties.conservationPreuves(), properties.preavisPreuves());
    }

    @Bean
    public PolitiqueSanction politiqueSanction(ModerationProperties properties, ImagesProperties images) {
        ReglesModeration regles = new ReglesModeration(
                properties.delaiSignalement(),
                properties.seuilSignalements(),
                properties.fenetre(),
                properties.memoire(),
                properties.dureeBannissement(),
                properties.dureeGrave());
        return new PolitiqueSanction(
                regles, new ReglesImages(images.seuilFlou(), images.seuilNudite(), images.temoinsMinimum()));
    }
}
