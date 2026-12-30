# 0016. Bannissement par adresse IP, après un nombre réglable de signalements

Statut : accepté (26/12/2026, demandé par Sidy). Complété par l'[ADR 0025](0025-adresse-ip-partagee.md) : une adresse partagée n'est plus bannie. Remplace, dans l'ADR 0007, la règle R2 (rapporteurs fiables), la graduation 24 h / 7 j / 30 j et le silence envers la personne signalée. Remplace, dans l'ADR 0015, « l'adresse n'est pas enregistrée ».

## Contexte

Vider ses cookies suffisait pour échapper à une suspension. Et seuls les visiteurs connus depuis 24 h comptaient : au lancement, personne ne pouvait être suspendu.

## Décision

- **Tout le monde peut signaler et chaque signalement compte**, sans condition d'ancienneté.
- **Au bout de `SIGNALEMENTS_AVANT_BANNISSEMENT` signalements en `SIGNALEMENTS_FENETRE_HEURES` heures, bannissement de `BANNISSEMENT_HEURES` heures.** Par défaut : 3 signalements en 24 h, 24 h de bannissement. La durée ne s'allonge plus avec les récidives.
- **Le compte et le bannissement suivent l'adresse IP**, en plus du cookie. Changer de cookie ou de réseau ne suffit donc pas, il faut changer les deux.
- Une machine compte une seule fois, même avec plusieurs cookies.
- Un signalement entre deux personnes de même adresse est enregistré et annoncé, mais ne compte pas : bannir l'adresse bannirait aussi la personne qui signale.
- La personne signalée est prévenue (`moderation.signale`), sans savoir par qui ni pourquoi.
- Chaque signalement est envoyé sur Telegram en une minute environ : motif, date, nombre de signalements reçus, bannissement. Jamais le chat, l'adresse ni un identifiant.
- Restent en place : deux images de nudité vues par des personnes fiables suffisent à bannir (au début de l'appel, ou parmi les captures d'un signalement, [ADR 0028](0028-verification-debut-appel-et-signalement.md)), et l'administrateur peut suspendre 30 jours sur une alerte grave.

## Adresse IP

Seule une empreinte (HMAC-SHA256 avec `VISITEUR_COOKIE_SECRET`) est enregistrée. En IPv6, elle porte sur la première moitié de l'adresse, car une machine change souvent la seconde. Changer la clé fait oublier les adresses bannies ; les bannissements par cookie tombent aussi, puisque tous les cookies changent. L'empreinte reste une donnée personnelle : elle suit les durées de l'ADR 0008.

## Conséquences

- **Une adresse IP n'est pas une personne.** Les opérateurs mobiles, un cybercafé, une école ou un foyer partagent une adresse entre beaucoup d'abonnés. Bannir une personne peut en bannir d'autres, et leurs signalements s'additionnent. Si des visiteurs innocents se plaignent, augmenter `SIGNALEMENTS_AVANT_BANNISSEMENT` ou réduire `BANNISSEMENT_HEURES`.
- À l'inverse, plusieurs personnes derrière une même adresse ne comptent que pour un seul signalement.
- Des personnes qui s'entendent peuvent faire bannir quelqu'un plus facilement qu'avant. L'appariement au hasard limite ce risque, et la contestation reste possible.
- Le bannissement est vérifié à l'ouverture de la connexion. Un autre visiteur de la même adresse, déjà connecté, n'est arrêté qu'à sa prochaine connexion.
- Une personne signalée après son départ du site n'est pas prévenue à son retour.
