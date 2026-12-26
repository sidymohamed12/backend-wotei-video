package sn.jokko.rencontre.domain.port.out;

public interface ConnexionsPort {

    /** Visiteurs connectés en ce moment. Un visiteur compte une seule fois. */
    int nombre();
}
