package sn.jokko.rencontre.application.usecase;

import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.rencontre.domain.model.MessageRelaye;
import sn.jokko.rencontre.domain.port.in.ConverserUseCase;
import sn.jokko.rencontre.domain.port.in.TrouverPairUseCase;
import sn.jokko.rencontre.domain.port.out.ConversationPort;
import sn.jokko.rencontre.domain.service.FiltreChat;
import sn.jokko.shared.domain.model.MessageChat;

@Service
@RequiredArgsConstructor
public class ConverserUseCaseImpl implements ConverserUseCase {

    private final TrouverPairUseCase trouverPair;
    private final ConversationPort conversations;
    private final Clock clock;

    @Override
    public MessageRelaye envoyer(UUID visiteurId, UUID rencontreId, String texte) {
        UUID pairId = trouverPair.pairDe(visiteurId, rencontreId);
        String filtre = FiltreChat.filtrer(texte);
        conversations.ajouter(rencontreId, new MessageChat(visiteurId, filtre, clock.instant()));
        return new MessageRelaye(pairId, filtre);
    }
}
