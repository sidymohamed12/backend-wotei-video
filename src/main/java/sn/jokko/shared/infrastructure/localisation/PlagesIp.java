package sn.jokko.shared.infrastructure.localisation;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Plages d'adresses IP triées, avec leur pays. Une ligne de fichier : première adresse, dernière adresse, pays.
 * Rangées dans des tableaux de nombres : plusieurs centaines de milliers de plages tiennent en quelques Mo.
 */
final class PlagesIp {

    private static final int CAPACITE_DEPART = 1 << 16;
    private static final int TAILLE_IPV4 = 4;
    private static final long PREFIXE_IPV4 = 0xFFFFL << 32;
    /**
     * Seule une adresse écrite en chiffres est acceptée : un nom provoquerait une requête DNS.
     * Spring met entre crochets une IPv6 reçue du proxy.
     */
    private static final Pattern ADRESSE =
            Pattern.compile("[0-9.]{7,15}|[0-9a-fA-F:.]*:[0-9a-fA-F:.]*|\\[[0-9a-fA-F:.]*:[0-9a-fA-F:.]*]");

    private long[] debutsHauts = new long[CAPACITE_DEPART];
    private long[] debutsBas = new long[CAPACITE_DEPART];
    private long[] finsHautes = new long[CAPACITE_DEPART];
    private long[] finsBasses = new long[CAPACITE_DEPART];
    private String[] pays = new String[CAPACITE_DEPART];
    private int taille;

    private PlagesIp() {
    }

    static PlagesIp lire(List<Path> fichiers) {
        PlagesIp plages = new PlagesIp();
        for (Path fichier : fichiers) {
            int avant = plages.taille;
            try (BufferedReader lecteur = Files.newBufferedReader(fichier)) {
                lecteur.lines().filter(ligne -> !ligne.isBlank()).forEach(plages::ajouter);
            } catch (IOException exception) {
                throw new UncheckedIOException("Base des pays illisible : " + fichier, exception);
            }
            if (plages.taille == avant) {
                throw new IllegalStateException("Base des pays vide : " + fichier);
            }
        }
        return plages;
    }

    Optional<String> chercher(String adresse) {
        if (adresse == null || !ADRESSE.matcher(adresse).matches()) {
            return Optional.empty();
        }
        Adresse cherchee;
        try {
            cherchee = Adresse.lire(adresse);
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
        int rang = dernierDebutAvant(cherchee);
        boolean trouvee = rang >= 0 && cherchee.comparer(finsHautes[rang], finsBasses[rang]) <= 0;
        return trouvee ? Optional.of(pays[rang]) : Optional.empty();
    }

    private int dernierDebutAvant(Adresse cherchee) {
        int bas = 0;
        int haut = taille - 1;
        while (bas <= haut) {
            int milieu = (bas + haut) >>> 1;
            if (cherchee.comparer(debutsHauts[milieu], debutsBas[milieu]) >= 0) {
                bas = milieu + 1;
            } else {
                haut = milieu - 1;
            }
        }
        return haut;
    }

    private void ajouter(String ligne) {
        String[] champs = ligne.split(",");
        if (champs.length != 3) {
            throw new IllegalStateException("Ligne inattendue dans la base des pays : " + ligne);
        }
        Adresse debut = Adresse.lire(champs[0]);
        Adresse fin = Adresse.lire(champs[1]);
        if (taille > 0 && debut.comparer(debutsHauts[taille - 1], debutsBas[taille - 1]) <= 0) {
            throw new IllegalStateException("Base des pays non triée : " + ligne);
        }
        if (taille == pays.length) {
            agrandir();
        }
        debutsHauts[taille] = debut.haut();
        debutsBas[taille] = debut.bas();
        finsHautes[taille] = fin.haut();
        finsBasses[taille] = fin.bas();
        // Une seule copie de chaque code en mémoire.
        pays[taille] = champs[2].trim().intern();
        taille++;
    }

    private void agrandir() {
        int capacite = taille * 2;
        debutsHauts = Arrays.copyOf(debutsHauts, capacite);
        debutsBas = Arrays.copyOf(debutsBas, capacite);
        finsHautes = Arrays.copyOf(finsHautes, capacite);
        finsBasses = Arrays.copyOf(finsBasses, capacite);
        pays = Arrays.copyOf(pays, capacite);
    }

    /** Une adresse sur 128 bits. Une IPv4 prend sa forme IPv6, ::ffff:a.b.c.d. */
    private record Adresse(long haut, long bas) {

        static Adresse lire(String texte) {
            byte[] octets;
            try {
                octets = InetAddress.getByName(texte).getAddress();
            } catch (UnknownHostException exception) {
                throw new IllegalArgumentException("Adresse IP illisible", exception);
            }
            ByteBuffer tampon = ByteBuffer.wrap(octets);
            return octets.length == TAILLE_IPV4
                    ? new Adresse(0, PREFIXE_IPV4 | Integer.toUnsignedLong(tampon.getInt()))
                    : new Adresse(tampon.getLong(), tampon.getLong());
        }

        int comparer(long autreHaut, long autreBas) {
            int ecart = Long.compareUnsigned(haut, autreHaut);
            return ecart == 0 ? Long.compareUnsigned(bas, autreBas) : ecart;
        }
    }
}
