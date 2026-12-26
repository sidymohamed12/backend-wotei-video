package sn.jokko.rencontre.domain.port.in;

public interface CompterEnLigneUseCase {

    /** Personnes sur la page de rencontre en ce moment : en recherche ou en appel. */
    int compter();
}
