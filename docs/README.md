# JOKKO : documentation de conception

Vidéo-chat aléatoire au format [OmeTV](https://ome.tv/), pour le Sénégal d'abord. État au 25/12/2026 : **conception terminée, projet back-end vide créé, aucune fonctionnalité codée**.

## Par où commencer

| Je veux… | Document |
|---|---|
| Comprendre le projet, les tâches, l'API et les tables | [Plan du MVP](plans/jokko-mvp.md) |
| Voir l'architecture en diagrammes | [System design](diagrams/jokko-system-design.md) |
| Savoir pourquoi un choix technique a été fait | [ADR](#adr--décisions-darchitecture) |
| Suivre un parcours étape par étape | [Flux](#flux) |
| Choisir un serveur et mettre l'API en ligne | [Déploiement](deploiement.md) |
| Connaître les coûts | [Dimensionnement et coûts](plans/jokko-paliers-couts.md) |
| Connaître les risques, la loi et les conditions d'ouverture | [Conformité et protection des mineurs](plans/jokko-conformite-moderation.md) |

## Choix faits par Sidy

| Sujet | Choix |
|---|---|
| Format | OmeTV |
| Plateforme | Web d'abord |
| Ouverture | 24 h sur 24 |
| Volume | 900 utilisateurs par jour au maximum |
| Modérateurs | Aucun |
| Offre premium | Aucune |
| Vérification d'âge, selfie, OCR | Pas pour l'instant, à préparer plus tard |
| Connexion | Facultative (compris comme : accès invité sans compte, **à confirmer**) |
| Analyse d'images | Idée d'un service Python à part |

## Propositions encore à valider

- **Connexion facultative par Google** ([ADR 0006](adr/0006-acces-invite-google-facultatif.md)).
- **Vidéo toujours relayée**, pour cacher l'adresse IP de chacun ([ADR 0002](adr/0002-transport-media-relais-turn.md)).
- **Règles de suspension** ([ADR 0007](adr/0007-moderation-automatique.md)) :
  - un signalement seul coupe l'appel, sans suspension ; les deux personnes peuvent se recroiser ([ADR 0020](adr/0020-se-recroiser.md)) ;
  - 3 signalements en 24 h, réglables, entraînent un bannissement de 24 h par adresse IP ([ADR 0016](adr/0016-bannissement-par-adresse-ip.md)) ;
  - une contestation est possible, traitée par Sidy.
- **« Je suis »** comme simple préférence d'appariement ([ADR 0005](adr/0005-appariement-redis-lua.md)).
- **Bêta sur invitation avant l'ouverture au public.** L'ouverture resterait bloquée tant que les conditions B1 à B7 ne sont pas remplies, dont une vérification d'âge réelle et une personne qui traite les alertes graves ([détail](plans/jokko-conformite-moderation.md)).

## Architecture en bref

```mermaid
flowchart LR
    N["Navigateur<br/>PWA Angular"]
    API["Back-end Spring Boot<br/>acces, rencontre, moderation"]
    PY["analyse-media<br/>Python, interne"]
    PG[("PostgreSQL")]
    RD[("Redis")]
    S3[("Stockage objet")]
    TURN["Relais vidéo<br/>Cloudflare TURN"]

    N -- "REST + WebSocket" --> API
    N -. "vidéo chiffrée" .-> TURN
    API --> PG
    API --> RD
    API --> S3
    API --> PY
```

1. Le visiteur appuie sur « Démarrer » et entre dans une file d'attente Redis.
2. Le back-end réunit deux visiteurs et leur transmet les messages de connexion WebRTC.
3. La vidéo passe par le relais Cloudflare. Le back-end ne la voit jamais.
4. La vidéo reçue reste floutée jusqu'à ce qu'une image soit jugée sûre. Les images suspectes partent vers le service Python.

## Technologies prévues

| Couche | Technologie | Décision |
|---|---|---|
| Front | Angular 22 (PWA), Tailwind, français et wolof | [0001](adr/0001-architecture-monolithe-modulaire.md) |
| Back-end | Java 21, Spring Boot 4.2, monolithe modulaire | [0001](adr/0001-architecture-monolithe-modulaire.md) |
| Vidéo | WebRTC, relais forcé | [0002](adr/0002-transport-media-relais-turn.md) |
| Relais | Cloudflare Realtime TURN, coturn en repli | [0003](adr/0003-fournisseur-turn.md) |
| Temps réel et chat | WebSocket natif Spring | [0004](adr/0004-signalisation-websocket.md) |
| Mise en relation | Redis 8 et script Lua, PostgreSQL en garde-fou | [0005](adr/0005-appariement-redis-lua.md) |
| Base de données | PostgreSQL 19, migrations Flyway | [0010](adr/0010-conventions-schema-donnees.md) |
| Détection sur le téléphone | NSFWJS | [0007](adr/0007-moderation-automatique.md) |
| Service Python | Python 3.12, FastAPI, ONNX Runtime, modèle Falconsai (à tester) | [0012](adr/0012-service-python-analyse-media.md) |
| Anti-robots | Cloudflare Turnstile | [0006](adr/0006-acces-invite-google-facultatif.md) |
| Hébergement | 1 VPS OVH en France, Docker Compose, Caddy ; front sur Netlify | [0009](adr/0009-hebergement-localisation.md) |

**Coût estimé** : 25 à 75 € par mois à 900 utilisateurs par jour, pour 20 minutes d'appel chacun ([calculs](plans/jokko-paliers-couts.md)).

## ADR : décisions d'architecture

Une ADR explique un choix : le contexte, les options comparées, la décision et ses conséquences.

| N° | Sujet | Statut |
|---|---|---|
| [0001](adr/0001-architecture-monolithe-modulaire.md) | Monolithe modulaire, PWA et service Python | proposé |
| [0002](adr/0002-transport-media-relais-turn.md) | Transport vidéo par relais forcé | proposé |
| [0003](adr/0003-fournisseur-turn.md) | Fournisseur du relais TURN | proposé |
| [0004](adr/0004-signalisation-websocket.md) | Signalisation et chat par WebSocket | proposé |
| [0005](adr/0005-appariement-redis-lua.md) | Mise en relation aléatoire | proposé |
| [0006](adr/0006-acces-invite-google-facultatif.md) | Accès invité, Google facultatif | proposé |
| [0007](adr/0007-moderation-automatique.md) | Modération et suspensions automatiques | proposé |
| [0008](adr/0008-suppression-retention-preuves.md) | Durée de conservation et preuves | proposé |
| [0009](adr/0009-hebergement-localisation.md) | Hébergement | proposé |
| [0010](adr/0010-conventions-schema-donnees.md) | Conventions de base de données | proposé |
| [0011](adr/0011-paiement-mobile-money.md) | Paiement mobile | **abandonné** |
| [0012](adr/0012-service-python-analyse-media.md) | Service Python `analyse-media` | proposé |
| [0013](adr/0013-visiteur-par-cookie-signe.md) | Visiteur reconnu par un seul cookie signé, sans JWT ni ticket | proposé |
| [0014](adr/0014-connexion-administrateur.md) | Connexion de l'administrateur : mot de passe et code Telegram | proposé |
| [0015](adr/0015-pays-par-adresse-ip.md) | Pays déduit de l'adresse IP, tous les pays ouverts | proposé |
| [0016](adr/0016-bannissement-par-adresse-ip.md) | Bannissement par adresse IP, après un nombre réglable de signalements | accepté |
| [0017](adr/0017-administration-complete.md) | Administration complète : bannissements à la main, statistiques, invitations | accepté |
| [0018](adr/0018-administration-en-local-seulement.md) | Administration utilisable depuis un seul port local, jamais mise en ligne | accepté |
| [0019](adr/0019-deploiement-automatique.md) | Déploiement automatique : le serveur vient chercher les versions | accepté |
| [0021](adr/0021-waf-et-serveur-ferme.md) | WAF Coraza sur le serveur, adresse DuckDNS gardée | accepté |
| [0022](adr/0022-appel-vocal-et-video.md) | Appel vocal ou vidéo, passage en vidéo d'un commun accord | à valider |
| [0023](adr/0023-domaine-jokko-live.md) | Adresse publique jokko.live | accepté |
| [0024](adr/0024-tunnel-cloudflare.md) | Cacher l'adresse IP derrière un tunnel Cloudflare | proposé |

Une ADR validée passe au statut `accepté`. Si un choix change ensuite, on écrit une nouvelle ADR qui remplace l'ancienne.

## Flux

- [Accès invité et connexion Google](flows/jokko-acces-invite.md)
- [Mise en relation, appel et bouton « Suivant »](flows/jokko-mise-en-relation.md)
- [Déconnexion et reprise](flows/jokko-deconnexion.md)
- [Signalement, suspension et contestation](flows/jokko-signalement-sanction.md)

## Pas encore vérifié

- Latence réelle du relais depuis Dakar.
- Fiabilité du détecteur de nudité sur de vraies images de webcam. Seul un petit essai a été fait ([ADR 0012](adr/0012-service-python-analyse-media.md)).
- Prix exacts du VPS OVH.
- Points juridiques marqués **[JURISTE]** dans le document de conformité.
- Rendu des diagrammes Mermaid, relus mais pas compilés.
