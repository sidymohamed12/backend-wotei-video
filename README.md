# wotei-video — back-end

Chat vidéo aléatoire en direct, pensé d'abord pour le Sénégal. Ce dépôt contient l'API et la documentation de conception.

## État

Socle technique en place : configuration, sécurité, base de données, Redis, Docker, CI. **Aucune fonctionnalité métier n'est encore écrite.** La suite est décrite dans `docs/plans/wotei-video-mvp.md`.

| Feature | Rôle | État |
|---|---|---|
| `shared`, `config` | erreurs, filtres, limitation de débit, sécurité | fait |
| `acces` | visiteurs invités, connexion | prévu |
| `rencontre` | mise en relation, signalisation | prévu |
| `moderation` | signalements, sanctions | prévu |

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

`docker-compose.mid-dev.yml` lance la même chose sans PostgreSQL, pour utiliser celui de la machine. Si un port est déjà pris, changer `DEV_DB_PORT`, `DEV_REDIS_PORT` ou `DEV_ANALYSE_MEDIA_PORT`, et adapter `DB_URL` ou `REDIS_PORT` au lancement de l'application.

Le service `analyse-media` de ces fichiers est **factice** : il ne regarde pas les images et les déclare toutes saines. Il n'existe pas en production.

## Configuration

Toutes les variables sont dans `.env.example`, avec leur rôle. Un test échoue si une variable utilisée n'y figure pas.

| Profil | Usage |
|---|---|
| `dev` | défaut, Swagger visible |
| `test` | activé par les tests |
| `prod` | variables d'environnement obligatoires, Swagger absent |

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

L'application n'écoute que sur `127.0.0.1:8080`, derrière un proxy HTTPS à installer sur le serveur. Ce proxy doit :

- **remplacer** l'en-tête `X-Forwarded-For` reçu, sinon un client peut choisir son IP et échapper à la limitation de débit ;
- n'ouvrir que `/api` vers l'extérieur.

La CI lance les tests et construit l'image. Elle ne la publie pas encore.

## Contribuer

Une branche par tâche (`feat/`, `fix/`, `core/`…), une PR vers `dev`. Commits au format `type(feature): réalisation`.
