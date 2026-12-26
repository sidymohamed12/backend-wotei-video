package sn.jokko.shared.domain.model;

import java.util.List;

/**
 * Une page de résultats.
 *
 * @param numero première page : 0
 * @param total  nombre d'éléments, toutes pages confondues
 */
public record Tranche<T>(List<T> elements, int numero, long total) {

    public static final int TAILLE = 50;

    public Tranche {
        elements = List.copyOf(elements);
    }

    public static long decalage(int numero) {
        return (long) numero * TAILLE;
    }
}
