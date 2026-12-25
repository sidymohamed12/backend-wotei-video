package sn.wotei.video.administration.infrastructure.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import sn.wotei.video.administration.domain.port.out.MotDePasseAdminPort;
import sn.wotei.video.administration.infrastructure.config.AdminProperties;

@Component
@RequiredArgsConstructor
public class MotDePasseAdminBcrypt implements MotDePasseAdminPort {

    private final BCryptPasswordEncoder encodeur = new BCryptPasswordEncoder();
    private final AdminProperties properties;

    @Override
    public boolean estCorrect(String motDePasse) {
        return encodeur.matches(motDePasse, properties.motDePasseHash());
    }
}
