package sn.wotei.video.rencontre.domain.service;

import java.util.regex.Pattern;

/** Masque liens, adresses e-mail et numéros de téléphone, contre le spam et les arnaques. */
public final class FiltreChat {

    private static final String MASQUE = "[masqué]";
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]{1,64}@[\\w-]{1,63}(?:\\.[\\w-]{1,63}){1,5}");
    private static final Pattern LIEN = Pattern.compile(
            "(?:https?://|www\\.)\\S+|\\b[\\w-]{2,63}\\.(?:com|net|org|sn|me|io|tv|app|gg|ly|fr|info|xyz)\\b(?:/\\S*)?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TELEPHONE = Pattern.compile("\\+?\\d(?:[ .()-]{0,2}\\d){7,14}");

    private FiltreChat() {
    }

    public static String filtrer(String texte) {
        String sansEmail = EMAIL.matcher(texte).replaceAll(MASQUE);
        String sansLien = LIEN.matcher(sansEmail).replaceAll(MASQUE);
        return TELEPHONE.matcher(sansLien).replaceAll(MASQUE);
    }
}
