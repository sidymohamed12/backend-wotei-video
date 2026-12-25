# 0004 — Signalisation et chat texte : WebSocket natif Spring, protocole JSON versionné, ticket d'ouverture à usage unique

## Statut

proposé (25/12/2026, révisé le 25/12/2026). À VALIDER par Sidy. **Ticket d'ouverture remplacé par le cookie de l'ADR 0013.**

## Contexte

La socket transporte cinq choses :
- l'état de la file d'attente (Démarrer / Arrêter) ;
- l'appariement ;
- les échanges SDP et ICE ;
- le **chat texte** affiché à côté de la vidéo (format OmeTV) ;
- les ordres de modération.

Le chat passe par le serveur, et non par un canal de données WebRTC. C'est ce qui permet de filtrer le spam et de joindre aux signalements des messages qu'aucun client ne peut avoir falsifiés.

Le principal est un **visiteur invité** ou connecté par Google (ADR 0006). Volume : environ 70 sockets au pic (estimé).

## Options

| Option | Avantages | Coûts |
|---|---|---|
| **A. WebSocket natif** (`spring-websocket`), protocole JSON maison | Trames légères, aucun broker, contrôle complet de la reprise | Validation et routage à écrire |
| B. STOMP | Destinations prêtes à l'emploi | Plus lourd, broker externe nécessaire dès qu'il y a plusieurs instances |
| C. Service managé (Ably, Pusher) | Rien à exploiter | Facturé au message, transfert de données, autorisation à écrire quand même |

## Décision

**A.**
- **Ouverture** : `wss://api.<domaine>/ws/v1?ticket=…`. Le ticket s'obtient par `POST /api/v1/rtc/tickets`, appelé avec le jeton Bearer du visiteur. Il est aléatoire (128 bits), à usage unique, valable 30 s, stocké dans Redis et consommé par `GETDEL`. Le JWT n'apparaît jamais dans l'URL.
- **Origine** : `Origin` est vérifiée en liste blanche à la poignée de main (`WS_ALLOWED_ORIGINS`).
- **Une seule socket active par visiteur** : la nouvelle ferme l'ancienne (code 4409).
- **Relais** : un message `rtc.*` ou `chat.*` n'est relayé que si l'émetteur est participant actif de `rencontreId`.
- **Tailles et débits** : SDP de 16 Ko au plus, ICE de 2 Ko, chat de 500 caractères. Au plus 20 messages par seconde et par socket, et 1 message de chat par seconde.
- **Filtre du chat** : les liens, numéros de téléphone et adresses e-mail sont remplacés par `[masqué]`, conformément à la règle anti-spam d'OmeTV. Les 50 derniers messages de chaque rencontre sont conservés **15 minutes** dans Redis (`chat:{rencontreId}`) pour pouvoir être joints à un signalement, puis supprimés.
- **Heartbeat et reprise** : heartbeat toutes les 15 s. Une socket sans réponse est déclarée morte après 30 s, et la rencontre reste reprenable pendant 10 s.
- **Une instance suffit** à ce volume. Le routage entre nœuds (clé `presence:{visiteurId}` et Redis Pub/Sub) est prévu dans la structure, mais **pas construit**.

## Conséquences

- La passerelle vit dans `shared/infrastructure/websocket`. Les gestionnaires de messages sont dans `rencontre/infrastructure/websocket`.
- CSRF : aucun cookie n'intervient dans le WebSocket (seulement le ticket et `Origin`), il n'y a donc rien à protéger de ce côté. Les endpoints REST suivent le schéma par défaut du skill.
- La spécification des messages est documentée par `documentaliste` dans `docs/http/`.
- Tests :
  - un ticket rejoué ferme la socket en 4401 ;
  - une `Origin` étrangère est refusée ;
  - un `rtc.*` ou `chat.*` adressé à une rencontre tierce n'est pas relayé ;
  - le filtre du chat masque liens et numéros ;
  - le dépassement de débit ferme la socket en 4429.

## Sources

`spring-websocket` est inclus dans le BOM Spring Boot 4.2 (https://spring.io/projects/spring-boot, officiel, consulté le 25/12/2026). Règle anti-spam : https://ome.tv/rules/ (consulté le 25/12/2026).
