package sn.jokko.rencontre.domain.model;

/** Pourquoi une rencontre se termine, vu par celui qui la termine. */
public enum RaisonFin {
    SUIVANT, ARRET, DECONNEXION, ECHEC_MEDIA, ERREUR_SERVEUR, SIGNALEMENT;

    /** Raison annoncée à l'autre personne. Elle n'apprend jamais qu'elle a été signalée. */
    public RaisonAnnoncee pourLePair() {
        return switch (this) {
            case SUIVANT, ARRET, SIGNALEMENT -> RaisonAnnoncee.PAIR_PARTI;
            case DECONNEXION -> RaisonAnnoncee.PAIR_DECONNECTE;
            case ECHEC_MEDIA -> RaisonAnnoncee.ECHEC_MEDIA;
            case ERREUR_SERVEUR -> RaisonAnnoncee.ERREUR_SERVEUR;
        };
    }

    /** Raison annoncée à celui qui termine. */
    public RaisonAnnoncee pourSoi() {
        return switch (this) {
            case SUIVANT, SIGNALEMENT -> RaisonAnnoncee.SUIVANT;
            case ARRET, DECONNEXION -> RaisonAnnoncee.ARRET;
            case ECHEC_MEDIA -> RaisonAnnoncee.ECHEC_MEDIA;
            case ERREUR_SERVEUR -> RaisonAnnoncee.ERREUR_SERVEUR;
        };
    }

    /** Après un départ choisi, on préfère présenter quelqu'un d'autre. Un échec technique ne compte pas. */
    public boolean eviteDeSeRetrouver() {
        return this == SUIVANT || this == ARRET || this == SIGNALEMENT;
    }
}
