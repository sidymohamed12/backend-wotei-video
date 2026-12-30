# JOKKO — back-end

Chat vidéo aléatoire en direct, pensé d'abord pour le Sénégal. Ce dépôt contient l'API et la documentation de conception.

## État

Deux visiteurs anonymes peuvent être mis en relation, se voir en vidéo, discuter et passer au suivant. Au début de l'appel, le site envoie des images de la vidéo reçue, et le serveur y cherche un sexe visible. **Il n'y a pas de contrôle d'âge : ne pas ouvrir au public.** Ce qui est fait, abandonné ou à faire est dans `docs/plans/jokko-mvp.md`.

| Feature | Rôle | État |
|---|---|---|
| `shared`, `config` | erreurs, filtres, limitation de débit, sécurité | fait |
| `acces` | entrée sans compte : règles, 18 ans déclarés, anti-robot, cookie signé, pays déduit de l'adresse IP | fait, sans Google |
| `rencontre` | mise en relation, vidéo, chat, Suivant et Arrêter, nombre de personnes en ligne | fait, l'appel survit à une coupure de 10 s |
| `moderation` | signalement, suspension automatique, contestation, alertes graves, analyse des images | fait |
| `administration` | connexion de l'administrateur, statistiques, journal | fait |

## Architecture

Un seul service Spring Boot, découpé par feature puis en `domain`, `application`, `infrastructure`. Le domaine ne dépend que de Java, et une feature n'en importe jamais une autre : `ArchitectureTest` le vérifie.

Java 21, Spring Boot 4.2, PostgreSQL 19, Redis 8, Flyway.

## Démarrage

Prérequis : JDK 21 et Docker.

```bash
docker compose -f docker-compose.dev.yml up -d
```

```bash
./mvnw spring-boot:run
```

Sans profil explicite, l'application démarre en `dev`. Swagger est sur http://localhost:8080/.

`docker-compose.mid-dev.yml` lance la même chose sans PostgreSQL, pour utiliser celui de la machine : indiquer alors `DB_URL`, `DB_USERNAME` et `DB_PASSWORD`.

PostgreSQL est exposé sur le port 55432 et Redis sur le 56379, pour ne pas gêner ceux déjà installés. Si un port est déjà pris, changer `DEV_DB_PORT`, `DEV_REDIS_PORT` ou `DEV_ANALYSE_MEDIA_PORT`, et adapter `DB_URL` ou `REDIS_PORT` au lancement de l'application.

### Détection de nudité

`analyse-media/` est un petit service Python interne qui note une image de 0 à 1. Compose le construit tout seul : la première fois prend quelques minutes, le temps de télécharger le modèle. Ses tests se lancent sans rien installer :

```bash
docker build --target test analyse-media
```

Le modèle est NudeNet 320n : seul un pénis ou un vagin visible compte, tout le reste du corps passe. Il est sous licence AGPL-3.0, à lire avant l'ouverture au public (ADR 0012). Son dataset est interdit.

Il reçoit les images du début de chaque appel, puis les captures d'un signalement pour nudité ([ADR 0028](docs/adr/0028-verification-debut-appel-et-signalement.md)). Les images ne sont jamais enregistrées. S'il est arrêté, la vidéo reste floue et personne n'est sanctionné. Seuils et règles : `docs/adr/0007-moderation-automatique.md`.

## Essayer la vidéo

Avec l'application lancée, servir la page d'essai, puis ouvrir **une fois http://localhost:4200 et une fois http://127.0.0.1:4200**. Ces deux adresses ont chacune leur cookie, donc deux visiteurs différents. Deux onglets de la même adresse seraient le même visiteur, et le second fermerait le premier :

```bash
python3 -m http.server 4200 --bind 127.0.0.1 -d outils/essai-video
```

Cocher « Image de test » pour se passer de caméra. Cette page sert au développement seulement.

L'interface d'administration est un projet Angular à part (`frontend-admin`), utilisé seulement en local, sur http://localhost:7943. Le serveur refuse l'administration depuis toute autre origine, même en production (`ADMIN_PORT`, [ADR 0018](docs/adr/0018-administration-en-local-seulement.md)). Le mot de passe local est dans `application-dev.yml`, et le code de connexion s'affiche dans la console.

Les messages échangés sur `/ws/v1` sont décrits au §4.2 de `docs/plans/jokko-mvp.md`. Le client doit envoyer un `ping` toutes les 10 secondes : sans message pendant 30 secondes, le serveur coupe la connexion.

## Signalements et bannissement

Chaque personne peut signaler celle qu'elle vient de rencontrer. La personne signalée est prévenue, et l'administrateur reçoit chaque signalement sur Telegram en une minute environ.

| Variable | Rôle | Défaut |
|---|---|---|
| `SIGNALEMENTS_AVANT_BANNISSEMENT` | nombre de signalements, venus de machines différentes | 3 |
| `SIGNALEMENTS_FENETRE_HEURES` | période où ils s'additionnent, en heures | 24 |
| `BANNISSEMENT_HEURES` | durée du bannissement, en heures | 24 |
| `ADRESSE_PARTAGEE_VISITEURS` | nombre de visiteurs en 24 h à partir duquel une adresse IP n'est plus bannie | 3 |

Le bannissement suit le cookie et l'adresse IP. Si plusieurs visiteurs se servent de cette adresse (réseau mobile, école), il ne suit que le cookie. Deux appareils sur le même Wi-Fi ont la même adresse : leurs signalements l'un contre l'autre ne comptent pas. **Pour essayer un bannissement, utiliser des réseaux différents.** Limites et raisons : [ADR 0016](docs/adr/0016-bannissement-par-adresse-ip.md) et [ADR 0025](docs/adr/0025-adresse-ip-partagee.md).

## Se recroiser et sévérité

| Variable | Rôle | Défaut |
|---|---|---|
| `RENCONTRE_RECROISER_MINUTES` | minutes avant que deux mêmes personnes puissent se recroiser, même seules en ligne. Vide : tout de suite | vide |
| `SEUIL_SEVERITE` | note de nudité à partir de laquelle une image est cachée, entre 0.01 et 0.6, avec un point. Plus bas = plus sévère | 0.25 |

Une valeur invalide empêche l'API de démarrer. À partir de 0,6, l'appel s'arrête toujours. Raisons : [ADR 0020](docs/adr/0020-se-recroiser.md) et [ADR 0007](docs/adr/0007-moderation-automatique.md).

## Alertes Telegram

1. Dans Telegram, écrire à `@BotFather`, envoyer `/newbot` et garder le jeton : c'est `TELEGRAM_BOT_TOKEN`.
2. Écrire un premier message au nouveau robot, sinon il ne peut pas répondre.
3. Ouvrir `https://api.telegram.org/bot<jeton>/getUpdates` : le nombre `chat.id` est `TELEGRAM_CHAT_ID`.

### Prévenir toute l'équipe

Par défaut, alertes et codes de connexion arrivent dans la discussion privée de l'administrateur. Ouvrir le robot ou lui écrire ne suffit pas à recevoir les alertes. Pour les partager :

1. Créer un groupe Telegram, y ajouter les collègues et le robot.
2. Écrire `/start@nom_du_robot` dans le groupe.
3. Ouvrir la même adresse `getUpdates` : le `chat.id` du groupe, qui commence par `-`, est `TELEGRAM_ALERTES_CHAT_ID`.

Les codes de connexion restent en privé. **Ne jamais mettre le numéro du groupe dans `TELEGRAM_CHAT_ID`** : toute l'équipe verrait les codes. Si Telegram transforme le groupe en « supergroupe », son numéro change : refaire l'étape 3.

`TELEGRAM_BOT_TOKEN` et `TELEGRAM_CHAT_ID` sont obligatoires en production, avec `ADMIN_MOT_DE_PASSE_HASH`. Le jeton est un secret : ne jamais le commiter.

## Configuration

Toutes les variables sont dans `.env.example`, avec leur rôle. Un test échoue si une variable utilisée n'y figure pas.

| Profil | Usage |
|---|---|
| `dev` | défaut, Swagger visible |
| `test` | activé par les tests |
| `prod` | variables d'environnement obligatoires, Swagger absent |

### Pays des visiteurs

Le serveur déduit le pays de l'adresse IP avec une base gardée en mémoire (`PAYS_IP_DOSSIER`), sans rien demander à un service extérieur ([ADR 0015](docs/adr/0015-pays-par-adresse-ip.md)). L'image Docker la télécharge pendant sa construction ; changer `PAYS_IP_MOIS` la renouvelle.

En développement, il n'y a pas de base : tout le monde vient du Sénégal, ou du pays donné par `PAYS_PAR_DEFAUT`.

## Tests

```bash
./mvnw verify
```

Docker doit tourner : les tests démarrent de vrais PostgreSQL et Redis. Le build échoue sous 80 % de lignes couvertes.

## Base de données

Migrations dans `src/main/resources/db/migration`. Une migration déjà appliquée ne se modifie jamais : on en ajoute une nouvelle.

## Production

Un seul serveur, sans Kubernetes (ADR 0009).

```bash
docker compose --env-file .env -f docker-compose.prod.yml up -d
```

Pour tester gratuitement et sans nom de domaine : `./outils/essai-gratuit.sh`.

Le choix du serveur et la mise en ligne pas à pas sont dans [docs/deploiement.md](docs/deploiement.md). Sans rien payer : [docs/deploiement-gratuit.md](docs/deploiement-gratuit.md).

Caddy est la seule porte d'entrée. Il obtient le certificat HTTPS de `API_DOMAINE`, n'ouvre que `/api` et `/ws`, et remplace l'en-tête `X-Forwarded-For` reçu, pour qu'un client ne puisse pas choisir son IP et échapper à la limitation de débit. L'application n'a aucun port publié, et ne croit cet en-tête que s'il vient de Caddy.

Sur le serveur gratuit, Caddy contient aussi un WAF (Coraza et règles OWASP) qui lit l'adresse, les en-têtes et le corps des requêtes. Réglages et vérification : [docs/waf-et-serveur-ferme.md](docs/waf-et-serveur-ferme.md).

JOKKO est à https://jokko.live. Le changement d'adresse, étape par étape : [docs/domaine-jokko-live.md](docs/domaine-jokko-live.md). Pour cacher l'adresse du serveur, préparé mais pas en ligne : [docs/tunnel-cloudflare.md](docs/tunnel-cloudflare.md).

Le front et l'API doivent être sur le même domaine, par exemple `jokko.example` et `api.jokko.example`, avec `COOKIE_DOMAINE=jokko.example`. Sinon le navigateur n'envoie pas le cookie du visiteur (ADR 0013).

`ACCES_CODES_INVITATION` limite l'entrée aux personnes qui ont un code. Laisser vide permet à l'administrateur de choisir : site ouvert à tous, ou réservé aux personnes qui ont un code créé depuis l'administration (ADR 0017). Turnstile (`TURNSTILE_SITE_KEY`, `TURNSTILE_SECRET`) est obligatoire.

Le relais vidéo Cloudflare est obligatoire en production (`CLOUDFLARE_TURN_KEY_ID`, `CLOUDFLARE_TURN_KEY_SECRET`). Sans lui, chaque personne pourrait lire l'adresse IP de l'autre : l'application refuse donc de démarrer.

La CI lance les tests et construit l'image. Chaque fusion dans `preprod` est ensuite mise en ligne toute seule : [docs/deploiement-automatique.md](docs/deploiement-automatique.md).

## Contribuer

Une branche par tâche (`feat/`, `fix/`, `core/`…), une PR vers `dev`. Commits au format `type(feature): réalisation`.
