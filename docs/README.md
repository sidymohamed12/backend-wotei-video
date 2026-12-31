# JOKKO : documentation de conception

Vidéo-chat aléatoire au format [OmeTV](https://ome.tv/), pour le Sénégal d'abord. État au 29/12/2026 : **en ligne sur `jokko.live`**, pas encore prêt pour une ouverture au public. Ce qui est fait, abandonné ou à faire : [plan](plans/jokko-mvp.md#état-au-29122026).

## Par où commencer

| Je veux… | Document |
|---|---|
| Comprendre le projet, les tâches, l'API et les tables | [Plan du MVP](plans/jokko-mvp.md) |
| Voir l'architecture en diagrammes | [System design](diagrams/jokko-system-design.md) |
| Savoir pourquoi un choix technique a été fait | [ADR](#adr--décisions-darchitecture) |
| Suivre un parcours étape par étape | [Flux](#flux) |
| Mettre en ligne sur le serveur actuel | [Déploiement gratuit](deploiement-gratuit.md), puis [automatique](deploiement-automatique.md) |
| Passer à une installation payante | [Déploiement](deploiement.md) |
| Analyser les images sur un second serveur | [Second serveur](second-serveur.md) |
| Mesurer la détection de nudité | [Mesure](mesure-nudite.md) |
| Régler le WAF et l'accès au serveur | [WAF et serveur fermé](waf-et-serveur-ferme.md) |
| Être prévenu d'une panne | [Surveillance](surveillance.md) |
| Savoir combien de monde le serveur supporte | [Test de charge](test-de-charge.md) |
| Gérer l'adresse du site | [jokko.live](domaine-jokko-live.md), [tunnel Cloudflare](tunnel-cloudflare.md) |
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
| Connexion | Accès sans compte |
| Langues | Français et anglais |
| Analyse d'images | Service Python à part |

## Encore à décider

- **Tunnel Cloudflare**, pour cacher l'adresse du serveur ([ADR 0024](adr/0024-tunnel-cloudflare.md)).
- **Conditions d'ouverture au public**, B1 à B7, dont une vérification d'âge réelle et une personne qui traite les alertes graves ([détail](plans/jokko-conformite-moderation.md)).

## Architecture en bref

```mermaid
flowchart LR
    N["Navigateur<br/>PWA Angular"]
    API["Back-end Spring Boot<br/>acces, rencontre, moderation, administration"]
    PY["analyse-media<br/>Python, interne"]
    PG[("PostgreSQL")]
    RD[("Redis")]
    TURN["Relais vidéo<br/>Cloudflare TURN"]

    N -- "REST + WebSocket" --> API
    N -. "vidéo chiffrée" .-> TURN
    API --> PG
    API --> RD
    API --> PY
```

1. Le visiteur appuie sur « Démarrer » et entre dans une file d'attente Redis.
2. Le back-end réunit deux visiteurs et leur transmet les messages de connexion WebRTC.
3. La vidéo passe par le relais Cloudflare. Le back-end ne la voit jamais.
4. La vidéo reçue reste floutée jusqu'à ce qu'une image soit jugée sûre. Le site en envoie une toutes les 3 secondes, jusqu'à 3 sûres de suite, puis plus aucune. Le service Python la note, puis elle est effacée. Un signalement pour nudité envoie les 6 dernières captures ([ADR 0028](adr/0028-verification-debut-appel-et-signalement.md)).

## Technologies

| Couche | Technologie | Décision |
|---|---|---|
| Front | Angular 22 (PWA), Tailwind, français et anglais | [0001](adr/0001-architecture-monolithe-modulaire.md) |
| Back-end | Java 21, Spring Boot 4.2, monolithe modulaire | [0001](adr/0001-architecture-monolithe-modulaire.md) |
| Vidéo | WebRTC, relais forcé | [0002](adr/0002-transport-media-relais-turn.md) |
| Relais | Cloudflare Realtime TURN, coturn en repli | [0003](adr/0003-fournisseur-turn.md) |
| Temps réel et chat | WebSocket natif Spring | [0004](adr/0004-signalisation-websocket.md) |
| Mise en relation | Redis 8 et script Lua, PostgreSQL en garde-fou | [0005](adr/0005-appariement-redis-lua.md) |
| Base de données | PostgreSQL 19, migrations Flyway | [0010](adr/0010-conventions-schema-donnees.md) |
| Service Python | Python 3.12, FastAPI, ONNX Runtime, modèle NudeNet | [0012](adr/0012-service-python-analyse-media.md) |
| Anti-robots | Cloudflare Turnstile | [0006](adr/0006-acces-invite-google-facultatif.md) |
| Hébergement | 1 serveur AWS à Stockholm pour l'API et le site, Docker Compose, Caddy avec WAF | [0021](adr/0021-waf-et-serveur-ferme.md) |
| Mise en ligne | GitHub Actions, le serveur vient chercher les images | [0019](adr/0019-deploiement-automatique.md) |

**Coût** : environ 20 $ par mois pour le serveur, payés par le crédit AWS au début. Le relais vidéo s'y ajoute au-delà de 1 000 Go par mois, vers 600 visiteurs par jour ([mesure](test-de-charge.md)).

## ADR : décisions d'architecture

Une ADR explique un choix : le contexte, les options comparées, la décision et ses conséquences.

| N° | Sujet | Statut |
|---|---|---|
| [0001](adr/0001-architecture-monolithe-modulaire.md) | Monolithe modulaire, PWA et service Python | accepté |
| [0002](adr/0002-transport-media-relais-turn.md) | Transport vidéo par relais forcé | accepté |
| [0003](adr/0003-fournisseur-turn.md) | Fournisseur du relais TURN | accepté |
| [0004](adr/0004-signalisation-websocket.md) | Signalisation et chat par WebSocket | accepté |
| [0005](adr/0005-appariement-redis-lua.md) | Mise en relation aléatoire | accepté |
| [0006](adr/0006-acces-invite-google-facultatif.md) | Accès invité ; Google et genre déclaré non construits | accepté |
| [0007](adr/0007-moderation-automatique.md) | Modération et suspensions automatiques | accepté, en partie remplacé par 0016 |
| [0008](adr/0008-suppression-retention-preuves.md) | Durée de conservation et preuves | accepté |
| [0009](adr/0009-hebergement-localisation.md) | Hébergement | **remplacé** : AWS |
| [0010](adr/0010-conventions-schema-donnees.md) | Conventions de base de données | accepté |
| [0011](adr/0011-paiement-mobile-money.md) | Paiement mobile | **abandonné** |
| [0012](adr/0012-service-python-analyse-media.md) | Service Python `analyse-media` | accepté |
| [0013](adr/0013-visiteur-par-cookie-signe.md) | Visiteur reconnu par un seul cookie signé, sans JWT ni ticket | accepté |
| [0014](adr/0014-connexion-administrateur.md) | Connexion de l'administrateur : mot de passe et code Telegram | accepté |
| [0015](adr/0015-pays-par-adresse-ip.md) | Pays déduit de l'adresse IP, tous les pays ouverts | accepté |
| [0016](adr/0016-bannissement-par-adresse-ip.md) | Bannissement par adresse IP, après un nombre réglable de signalements | accepté |
| [0017](adr/0017-administration-complete.md) | Administration complète : bannissements à la main, statistiques, invitations | accepté |
| [0018](adr/0018-administration-en-local-seulement.md) | Administration utilisable depuis un seul port local, jamais mise en ligne | accepté |
| [0019](adr/0019-deploiement-automatique.md) | Déploiement automatique : le serveur vient chercher les versions | accepté |
| [0020](adr/0020-se-recroiser.md) | Se recroiser après « Suivant » ou un signalement | accepté |
| [0021](adr/0021-waf-et-serveur-ferme.md) | WAF Coraza sur le serveur, adresse DuckDNS gardée | accepté |
| [0022](adr/0022-appel-vocal-et-video.md) | Appel vocal ou vidéo, passage en vidéo d'un commun accord | accepté, vocal en pause |
| [0023](adr/0023-domaine-jokko-live.md) | Adresse publique jokko.live | accepté |
| [0024](adr/0024-tunnel-cloudflare.md) | Cacher l'adresse IP derrière un tunnel Cloudflare | proposé |
| [0025](adr/0025-adresse-ip-partagee.md) | Une adresse IP partagée n'est pas bannie | accepté |
| [0026](adr/0026-surveillance-exterieure.md) | Surveillance depuis l'extérieur | accepté |
| [0027](adr/0027-analyse-second-serveur.md) | Analyse d'image sur un second serveur, avec reprise sur le premier | accepté |
| [0028](adr/0028-verification-debut-appel-et-signalement.md) | Images vérifiées au début de l'appel, puis après un signalement pour nudité | proposé |

Une ADR validée passe au statut `accepté`. Si un choix change ensuite, on écrit une nouvelle ADR qui remplace l'ancienne.

## Flux

- [Accès invité](flows/jokko-acces-invite.md)
- [Mise en relation, appel et bouton « Suivant »](flows/jokko-mise-en-relation.md)
- [Déconnexion et reprise](flows/jokko-deconnexion.md)
- [Signalement, suspension et contestation](flows/jokko-signalement-sanction.md)

## Pas encore vérifié

- Latence réelle du relais depuis Dakar.
- Fiabilité du détecteur de nudité sur de vraies images de webcam. Seul un petit essai a été fait ([ADR 0012](adr/0012-service-python-analyse-media.md)).
- Capacité du vrai serveur : le [test de charge](test-de-charge.md) a été fait sur une copie bridée.
- Points juridiques marqués **[JURISTE]** dans le document de conformité.
