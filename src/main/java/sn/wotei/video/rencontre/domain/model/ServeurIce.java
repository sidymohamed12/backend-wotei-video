package sn.wotei.video.rencontre.domain.model;

import java.util.List;

/** Serveur STUN ou TURN. Identifiants absents pour un serveur STUN. */
public record ServeurIce(List<String> urls, String username, String credential) {

    public ServeurIce {
        urls = List.copyOf(urls);
    }

    /** Les identifiants ne doivent jamais finir dans un journal. */
    @Override
    public String toString() {
        return "ServeurIce[urls=" + urls + "]";
    }
}
