package sn.jokko.administration.infrastructure.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import sn.jokko.administration.domain.port.out.MotDePasseAdminPort;
import sn.jokko.administration.infrastructure.config.AdminProperties;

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
