package sn.wotei.video.moderation.domain.port.in;

public interface NotifierAdminUseCase {

    /** Un seul message pour tout ce qui est nouveau. Rejouable : rien n'est marqué si l'envoi échoue. */
    void notifier();
}
