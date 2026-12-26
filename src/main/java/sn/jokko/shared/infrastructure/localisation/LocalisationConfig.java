package sn.jokko.shared.infrastructure.localisation;

import java.nio.file.Path;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.jokko.shared.domain.port.out.LocalisationPort;

@Configuration
public class LocalisationConfig {

    /** Sans base, donc en développement, tout le monde vient du pays par défaut. */
    @Bean
    public LocalisationPort localisation(LocalisationProperties properties) {
        if (!properties.configure()) {
            return adresseIp -> properties.parDefaut();
        }
        Path dossier = Path.of(properties.dossier());
        // Dans cet ordre : une adresse IPv4 est rangée avant toutes les adresses IPv6 publiques.
        PlagesIp plages = PlagesIp.lire(List.of(dossier.resolve("ipv4.csv"), dossier.resolve("ipv6.csv")));
        return new LocalisationParPlages(plages, properties.parDefaut());
    }
}
