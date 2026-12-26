package sn.jokko.shared.infrastructure.telegram;

import lombok.extern.slf4j.Slf4j;
import sn.jokko.shared.domain.port.out.MessageAdminPort;

/** Remplace Telegram quand aucun robot n'est réglé, en développement. */
@Slf4j
public class MessageAdminConsole implements MessageAdminPort {

    @Override
    public void envoyerEnPrive(String texte) {
        log.info("Message Telegram simulé, en privé : {}", texte);
    }

    @Override
    public void envoyerAlerte(String texte) {
        log.info("Message Telegram simulé, alerte : {}", texte);
    }
}
