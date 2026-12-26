package sn.jokko.shared.infrastructure.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import sn.jokko.shared.domain.port.out.PaysOuvertPort;

@Component
@RequiredArgsConstructor
public class JdbcPaysOuvertAdapter implements PaysOuvertPort {

    private final JdbcClient jdbc;

    @Override
    public boolean estOuvert(String pays) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM politique_pays WHERE code = ? AND actif)")
                .param(pays)
                .query(Boolean.class)
                .single();
    }
}
