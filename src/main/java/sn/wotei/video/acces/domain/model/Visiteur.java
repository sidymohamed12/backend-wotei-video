package sn.wotei.video.acces.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Une personne anonyme, reconnue d'une visite à l'autre par le cookie de son navigateur. */
public final class Visiteur {

    private final UUID id;
    private final String pays;
    private final String reglesVersion;
    private final Instant reglesAccepteesLe;

    public Visiteur(UUID id, String pays, String reglesVersion, Instant reglesAccepteesLe) {
        this.id = Objects.requireNonNull(id);
        this.pays = Objects.requireNonNull(pays);
        this.reglesVersion = Objects.requireNonNull(reglesVersion);
        this.reglesAccepteesLe = Objects.requireNonNull(reglesAccepteesLe);
    }

    public UUID id() {
        return id;
    }

    public String pays() {
        return pays;
    }

    public String reglesVersion() {
        return reglesVersion;
    }

    public Instant reglesAccepteesLe() {
        return reglesAccepteesLe;
    }

    public boolean aAccepte(String version) {
        return reglesVersion.equals(version);
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof Visiteur visiteur && id.equals(visiteur.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
