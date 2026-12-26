package sn.jokko.shared.domain.port.out;

public interface LocalisationPort {

    /** Code réservé par la norme ISO 3166, jamais donné à un vrai pays. */
    String INCONNU = "ZZ";

    /** Pays d'où vient cette adresse IP, en deux lettres. L'adresse n'est ni gardée ni transmise. */
    String paysDe(String adresseIp);
}
