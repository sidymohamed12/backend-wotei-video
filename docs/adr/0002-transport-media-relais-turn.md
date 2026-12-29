# 0002 — Transport média : WebRTC chiffré de bout en bout, relais TURN forcé pour tous, pour masquer l'IP

## Statut

accepté (29/12/2026, une fois en ligne). Débit plafonné par le site à 0,37 Mbit/s par sens ([test de charge](../test-de-charge.md)).

## Contexte

Chaque rencontre est un appel vidéo entre deux inconnus, presque toujours des **invités sans compte** (ADR 0006), sur des réseaux mobiles sénégalais qui pratiquent le NAT opérateur (CGNAT).

En pair à pair direct, chaque navigateur voit l'**adresse IP publique** de l'autre. Sur mobile en CGNAT, elle est peu précise. Sur une box fibre, elle situe le foyer approximativement. Entre inconnus, c'est un risque de harcèlement.

Volume : au plus 900 utilisateurs par jour, soit 270 000 minutes d'appel par mois selon l'hypothèse de 20 minutes par jour (calculs dans `docs/plans/jokko-paliers-couts.md`).

## Options

| | A. P2P direct, TURN seulement si nécessaire | **B. Relais TURN forcé pour tous** (`iceTransportPolicy: 'relay'`) | C. SFU (Cloudflare Realtime SFU ou LiveKit) |
|---|---|---|---|
| IP visible par le pair | **oui** | non (seule l'IP du relais apparaît) | non |
| Trafic relayé par mois | environ 468 Go (30 % d'appels relayés) à 780 Go (50 %) | environ **1 561 Go** | environ 1 561 Go |
| Coût Cloudflare (0,05 $/Go, 1 000 Go offerts) | 0 $ | **environ 28 $** (environ 106 $ à 40 min par jour) | même grille, environ 28 $ |
| Latence | minimale si le trafic reste local | + un détour par le relais. Négligeable si Cloudflare a un relais à Dakar, sinon environ +80 à 120 ms (estimé, **à mesurer**) | identique à B |
| Modération côté serveur | impossible | impossible : le relais ne transporte que du SRTP chiffré | possible, au prix d'un robot qui s'abonne aux pistes, donc d'un développement lourd |
| Résilience à un redémarrage du back-end | les appels continuent | les appels continuent | dépend du SFU |
| Complexité | WebRTC natif | identique à A, avec une seule ligne de configuration en plus | SDK et composant supplémentaires |

## Décision

**B.** Relais forcé pour tous, sans exception. Ce choix coûte environ 28 $ par mois en plus au volume maximal et protège l'IP de chaque invité. Le média reste chiffré de bout en bout (DTLS-SRTP), le serveur n'y a pas accès.

On revient à **A** (P2P avec relais facultatif, présenté comme une option « confidentialité ») si la mesure de la phase A dépasse **250 ms de RTT au 75e centile**.

**C** reste en réserve. On ne le réexamine que si la détection côté client se révèle insuffisante, ou si la loi impose une capture côté serveur.

Réglages imposés :
- deux profils vidéo : **standard** (360p, 20 i/s, environ 400 kbit/s) et **économie data** (240p, 15 i/s, environ 150 kbit/s, actif par défaut sur réseau mobile) ;
- un repli **audio seul** quand la bande passante s'effondre ;
- Opus à 24-32 kbit/s ;
- une télémétrie en fin d'appel : RTT et type de candidat.

## Conséquences

- La modération repose sur le **client récepteur** (ADR 0007). C'est une limite assumée et documentée.
- Le transport est isolé derrière l'interface front `TransportMedia`. Le message `appariement.trouve` porte `modeMedia` (`RELAIS` aujourd'hui), ce qui permet de changer de mode plus tard.
- Aucun flux n'est stocké ni enregistré.

## Sources

- Cloudflare Realtime TURN et SFU : 0,05 $/Go facturé sur le trafic sortant, 1 000 Go offerts par mois et partagés, allocation anycast au centre le plus proche. https://developers.cloudflare.com/realtime/turn/faq/ (page modifiée le 18/12/2026) et https://developers.cloudflare.com/realtime/pricing/ (officiel, consultés le 25/12/2026).
- Taux de relais de 20 à 30 % en mode P2P : https://bloggeek.me/webrtcglossary/turn/ (retour d'expérience).
- LiveKit v1.14.1, licence Apache 2.0 : https://github.com/livekit/livekit/releases (officiel, consulté le 25/12/2026).
