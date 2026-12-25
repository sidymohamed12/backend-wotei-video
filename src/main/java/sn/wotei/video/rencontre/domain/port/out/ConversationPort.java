package sn.wotei.video.rencontre.domain.port.out;

import java.util.List;
import java.util.UUID;
import sn.wotei.video.shared.domain.model.MessageChat;

/** Copie du chat, oubliée peu après le dernier message. */
public interface ConversationPort {

    void ajouter(UUID rencontreId, MessageChat message);

    List<MessageChat> lire(UUID rencontreId);
}
