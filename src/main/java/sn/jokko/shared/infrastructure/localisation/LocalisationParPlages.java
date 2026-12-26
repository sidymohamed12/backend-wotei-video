package sn.jokko.shared.infrastructure.localisation;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import sn.jokko.shared.domain.port.out.LocalisationPort;

/** Cherche le pays dans une base gardée en mémoire : aucune adresse IP ne quitte le serveur. */
@RequiredArgsConstructor
public class LocalisationParPlages implements LocalisationPort {

    /** Codes connus de la table politique_pays. Le Kosovo n'a pas de code ISO officiel. */
    private static final Set<String> CONNUS = connus();

    private final PlagesIp plages;
    private final String parDefaut;

    @Override
    public String paysDe(String adresseIp) {
        return plages.chercher(adresseIp).filter(CONNUS::contains).orElse(parDefaut);
    }

    private static Set<String> connus() {
        Set<String> codes = new HashSet<>(Set.of(Locale.getISOCountries()));
        codes.add("XK");
        return codes;
    }
}
