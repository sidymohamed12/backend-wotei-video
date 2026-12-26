package sn.jokko.rencontre.application.usecase;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.rencontre.domain.port.in.CompterEnLigneUseCase;
import sn.jokko.rencontre.domain.port.out.ConnexionsPort;

@Service
@RequiredArgsConstructor
public class CompterEnLigneUseCaseImpl implements CompterEnLigneUseCase {

    private final ConnexionsPort connexions;

    @Override
    public int compter() {
        return connexions.nombre();
    }
}
