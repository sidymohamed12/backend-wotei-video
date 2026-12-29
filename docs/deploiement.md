# Mettre l'API en ligne

Trois façons de faire :

- **tester gratuitement, sans nom de domaine**, depuis son ordinateur : juste en dessous ;
- **mettre en ligne gratuitement, 24 h sur 24**, avec une adresse fixe : [deploiement-gratuit.md](deploiement-gratuit.md) ;
- **mettre en ligne sur un serveur payant, avec un nom de domaine** (ADR 0009) : à partir du point 1.

**Ne pas ouvrir au public avec ce guide seul.** Il manque encore l'envoi des images par le site, le contrôle d'âge et le texte des règles. Garder des codes d'invitation (`ACCES_CODES_INVITATION`).

## Essai gratuit, sans nom de domaine

Il faut Docker, Node et le dossier du front à côté de celui du back.

```bash
./outils/essai-gratuit.sh
```

Le script construit le site, lance l'API et ouvre un tunnel Cloudflare gratuit, sans compte. Il affiche une adresse en `https://….trycloudflare.com` et un code d'invitation à donner aux testeurs. Pour couper :

```bash
./outils/essai-gratuit.sh arreter
```

Le site et l'API ont la même adresse : le cookie du visiteur passe donc sans domaine acheté.

À savoir :

- L'ordinateur doit rester allumé et connecté. L'adresse change à chaque démarrage.
- Cloudflare réserve ces tunnels aux tests : aucune garantie de disponibilité.
- **Sans relais, chaque testeur peut voir l'adresse IP de l'autre**, et certains réseaux mobiles bloquent la vidéo. Pour l'éviter, remplir `ESSAI_TURN_KEY_ID` et `ESSAI_TURN_KEY_SECRET` dans `.env.essai`, avec `ESSAI_RELAIS_FORCE=true`.
- L'anti-robot utilise des clés d'essai qui acceptent tout le monde : seul le code d'invitation protège l'entrée. Ne pas le publier.
- Les alertes Telegram s'écrivent dans les journaux de l'application.

Sans laisser son ordinateur allumé, il existe deux serveurs gratuits : AWS (2 Go, 6 mois au plus) et Oracle (12 Go, sans limite de temps, mais la place peut manquer et un serveur peu utilisé peut être repris).

## 1. Choix de l'hébergeur

Prix lus sur les pages officielles le 26/12/2026, à revérifier au moment de commander.

| Offre | Pour ce prix | Par mois | Avis |
|---|---|---|---|
| **OVHcloud VPS-1**, France possible | 2 vCores, 4 Go, 40 Go, trafic illimité, sauvegarde hebdomadaire | **3,81 € HT** (4,57 € TTC) | **suffit pour les tests** |
| OVHcloud VPS-2 | 4 vCores, 8 Go, 75 Go, mêmes services | 7,21 € HT (8,65 € TTC) | à prendre pour l'ouverture, avec l'analyse des images |
| Contabo Cloud VPS 4 | 4 vCPU, 8 Go, 100 Go | environ 5,76 €, engagement de 24 mois | sauvegarde en option |
| Hetzner CPX22 | 2 vCPU, 4 Go, 80 Go, 20 To | 16,99 € HT (Finlande), 19,99 € HT (Allemagne) | plus cher, affiché indisponible ce jour-là |
| Fly.io | 1 Go de RAM et PostgreSQL géré | environ 12 $, plus Redis | facturation à l'usage, plus de réglages |
| Railway | 1 Go de RAM, bases facturées à l'usage | au moins 10 $, total non calculable d'avance | facture variable |
| Render | 2 Go de RAM, PostgreSQL, Redis | 41 $ | le plus simple, le plus cher |

Les offres gratuites ne conviennent pas : celle de Render s'endort après 15 minutes sans trafic et efface sa base après 30 jours.

La durée d'engagement liée au prix d'OVHcloud est à lire dans son configurateur. Un VPS-1 passe en VPS-2 plus tard sans réinstaller.

## 2. Ce qu'il faut avant de commencer

| Quoi | Où | Prix | Variables |
|---|---|---|---|
| Un nom de domaine | n'importe quel bureau d'enregistrement | environ 10 à 15 € par an, estimé | `API_DOMAINE`, `COOKIE_DOMAINE`, `CORS_ALLOWED_ORIGINS` |
| Un serveur | tableau ci-dessus | dès 3,81 € HT par mois | |
| Turnstile (anti-robot) | tableau de bord Cloudflare | gratuit | `TURNSTILE_SITE_KEY`, `TURNSTILE_SECRET` |
| Relais vidéo | Cloudflare, Realtime > TURN Server | 1 000 Go gratuits par mois | `CLOUDFLARE_TURN_KEY_ID`, `CLOUDFLARE_TURN_KEY_SECRET` |
| Robot d'alerte | Telegram, `@BotFather` (voir le README) | gratuit | `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`, et `TELEGRAM_ALERTES_CHAT_ID` pour un groupe |

Le domaine est indispensable : le site et l'API doivent le partager, sinon le navigateur n'envoie pas le cookie du visiteur (ADR 0013). L'adresse `jokko-sn.netlify.app` ne peut donc pas appeler l'API.

## 3. Domaine

Avec `mondomaine.sn` comme exemple :

| Nom | Type | Vers |
|---|---|---|
| `api.mondomaine.sn` | A | adresse IPv4 du serveur |
| `mondomaine.sn` | selon Netlify | le site, réglé dans Netlify |

Si le domaine est géré par Cloudflare, laisser `api` en « DNS only ». Derrière son proxy, tous les visiteurs auraient la même adresse IP pour la limitation de débit.

## 4. Préparer le serveur

Choisir Debian ou Ubuntu, se connecter en SSH avec une clé, installer [Docker](https://docs.docker.com/engine/install/), puis n'ouvrir que les ports 22, 80 et 443 dans le pare-feu de l'hébergeur.

La branche `preprod` doit d'abord avoir reçu `dev`. Si le dépôt est privé, GitHub demande un jeton d'accès en lecture.

```bash
git clone --branch preprod https://github.com/sidymohamed12/backend-wotei-video.git jokko
```

```bash
cd jokko && cp .env.example .env && chmod 600 .env
```

Remplir `.env`. Quatre secrets se fabriquent sur place, un différent pour chacun : `DB_PASSWORD` (recopié dans `FLYWAY_PASSWORD`), `REDIS_PASSWORD`, `VISITEUR_COOKIE_SECRET` et `ANALYSE_MEDIA_TOKEN`.

```bash
openssl rand -hex 32
```

L'empreinte du mot de passe administrateur, à mettre entre apostrophes et sans le « : » du début :

```bash
docker run --rm -it httpd:2-alpine htpasswd -nBC 12 ""
```

Vérifier qu'il ne reste aucune valeur d'exemple. Cette commande ne doit rien afficher :

```bash
grep -nE '^[A-Z_]+=.*(change-me|example)' .env
```

## 5. Démarrer

```bash
docker compose --env-file .env -f docker-compose.prod.yml up -d --build --wait
```

La première construction prend plusieurs minutes et plusieurs Go de disque, surtout pour préparer le service de détection de nudité. Ensuite, depuis n'importe quel ordinateur :

```bash
curl -i https://api.mondomaine.sn/api/v1/acces
```

La réponse attendue est `200`, avec `"pret":false`. En cas d'échec :

```bash
docker compose --env-file .env -f docker-compose.prod.yml logs --tail 100 app analyse-media caddy
```

Caddy a le même WAF et les mêmes limites que le serveur gratuit. Il commence par observer : lire les journaux quelques jours, puis mettre `WAF_MODE=On` dans `.env` ([guide](waf-et-serveur-ferme.md#2-passer-en-blocage)).

## 6. Brancher le site

1. Netlify : ajouter le domaine au site, puis la variable `NG_APP_API_URL=https://api.mondomaine.sn`, et relancer un déploiement.
2. Turnstile : autoriser `mondomaine.sn`.
3. Ouvrir le site sur deux appareils avec un code d'invitation, et faire un appel.

## 7. Mettre à jour

```bash
git pull --ff-only && docker compose --env-file .env -f docker-compose.prod.yml up -d --build --wait
```

L'API redémarre : comptez une courte coupure. Une migration de base ne s'annule pas en revenant à l'ancien code. Faire une copie de la base avant :

```bash
docker compose --env-file .env -f docker-compose.prod.yml exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB"' > jokko-$(date +%F).dump
```

**Serveur installé avant la détection de nudité** : ajouter d'abord `ANALYSE_MEDIA_TOKEN` dans `.env`, sinon la commande refuse de démarrer.

## 8. Reste à faire avant l'ouverture au public

- Sauvegarde chiffrée chaque nuit hors du serveur, avec un essai de restauration (ADR 0009). La sauvegarde hebdomadaire d'OVHcloud reste dans le même centre de données.
- [Surveillance](surveillance.md) : elle contrôle la page d'accueil et l'API à la même adresse, donc à adapter pour une API sur son propre domaine.
- Conditions de `docs/plans/jokko-conformite-moderation.md`.

## Sources

- https://www.ovhcloud.com/fr/vps/
- https://contabo.com/en/vps/
- https://www.hetzner.com/cloud/regular-performance/
- https://render.com/pricing et https://render.com/docs/free
- https://railway.com/pricing
- https://docs.fly.io/about/pricing
- https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/do-more-with-tunnels/trycloudflare/
- https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm
