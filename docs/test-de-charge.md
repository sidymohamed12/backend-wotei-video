# Test de charge

Fait les 29 et 30/12/2026 sur une copie locale, jamais sur le vrai site. Script : [`outils/charge/essai-charge.mjs`](../outils/charge/essai-charge.mjs).

## Ce que le serveur supporte

Avec l'ancienne vérification, toutes les 10 s pendant tout l'appel. Depuis l'ADR 0028, voir [plus bas](#vérifier-seulement-le-début-de-lappel-adr-0028).

| Visiteurs en même temps | Attente d'une personne (95 % sous) | Images analysées | Analyse d'une image (médiane / 95 % sous) | Processeur | Mémoire |
|---|---|---|---|---|---|
| 40 | 0,8 s | 100 % | 0,3 s / 1,1 s | 65 % | 0,9 Go |
| **70** | **0,6 s** | **88 à 90 %** | 0,5 à 0,7 s / 1,8 s | 84 à 86 % | 1,0 Go |
| 100 | 0,7 s | 57 % | 1,3 s / 2,6 s | 91 % | 1,0 Go |

- **Objectif tenu à 70 visiteurs** : la mise en relation reste bien sous 3 s, et aucune connexion n'est refusée.
- **Le processeur s'épuise en premier**, pas la mémoire. L'analyse des images et le WAF en prennent l'essentiel.
- **La limite est d'environ 70 visiteurs.** Au-delà, des images ne sont plus analysées. Au début d'un appel, l'image reste alors floue, et la personne peut choisir de l'afficher après 3 s : la protection baisse, l'appel continue.

## Avec un second serveur

L'analyse d'image tourne sur un [second serveur](second-serveur.md), bridé comme le premier. Images analysées :

| Visiteurs en même temps | Un serveur | Deux serveurs |
|---|---|---|
| 40 | 99 % | |
| 70 | 65 % | 100 % |
| 100 | 50 % | 100 % |
| **130** | | **95 %** |
| 160 | | 85 % |
| 100, second serveur arrêté en route | | 79 % sur tout l'essai |

- **La limite passe d'environ 70 à environ 130 visiteurs.** Le second serveur s'épuise alors en premier (100 %), le premier est à 86 %.
- Aucune connexion perdue pendant la panne.
- Avec 30 visiteurs, trois pannes de 15 s (second arrêté, liaison coupée, second figé) : **954 images envoyées, 954 analysées**. La plus lente a pris 2,1 s.

Ce banc est plus sévère que celui du premier tableau, où un seul serveur tenait 88 % à 70 visiteurs : les deux tableaux ne se comparent pas entre eux.

## Vérifier seulement le début de l'appel (ADR 0028)

Mesuré les 29 et 30/12/2026, avant et après l'[ADR 0028](adr/0028-verification-debut-appel-et-signalement.md). Part des images analysées, un chiffre par essai :

| Appels | Visiteurs en même temps | Un serveur, avant | Un serveur, après | Deux serveurs, avant | Deux serveurs, après |
|---|---|---|---|---|---|
| 5 min | 70 | 73 %, 70 %, 57 %* | | | |
| 5 min | 100 | 46 % | 94 %, 100 %, 100 % | 99 % | |
| 5 min | **130** | | **64 %, 98 %, 100 %*** | 74 % | |
| 5 min | 160 | | 57 % | | 100 % |
| 5 min | 200 | | | | 100 % |
| 5 min | **250** | | 63 % | | **96 %, 100 %** |
| 30 s | 40 | 99 % | | | |
| 30 s | **55** | | **100 %** | | |
| 30 s | 70 | 49 % | 84 % | | |
| 30 s | 100 | | 47 % | 73 % | 100 % |
| 30 s | **130** | | | | **97 %** |
| 30 s | 160 | | | | 79 % |
| 30 s | 250 | | 53 % | | 73 % |

Arrivées en 60 s, essais de 3 min. * : arrivées en 160 s, essai de 8 min.

- **Appels de 5 min, un serveur** : 100 visiteurs tiennent à chaque essai, 130 dans deux essais sur trois. Le processeur est alors à 44 à 57 % en moyenne : c'est l'arrivée de tous en même temps qui sature, pas la durée des appels.
- **Appels de 5 min, deux serveurs** : 250 tiennent. Au-delà, pas mesuré.
- **Appels de 30 s** : le gain est plus faible, car le contrôle du début occupe déjà une bonne part de l'appel. Un serveur tient 55 visiteurs, deux en tiennent 130.
- 100 visiteurs, un serveur, avec 8 signalements pour nudité et leurs captures : 100 % des images analysées.
- L'« avant » est l'ancienne cadence du site, envoyée à la même API.

### 250 visiteurs en même temps

| Essai de 3 min | Images analysées | Image nette en moins de 3 s | Attente d'une personne (95 % sous) | Connexions perdues |
|---|---|---|---|---|
| **Deux serveurs, appels de 5 min** | **100 %** | **100 % des appels** | **0,5 s** | **0** |
| Deux serveurs, appels de 5 min, arrivées en 20 s | 89 % | 57 % | 1,8 s | 2 |
| Deux serveurs, appels de 30 s | 73 % | 27 % | 2,4 s | 115 |
| Un serveur, appels de 5 min | 63 % | 47 % | 3,4 s | 17 |
| Un serveur, appels de 30 s | 53 % | 7 % | 4,5 s | 101 |

- **250 visiteurs demandent deux serveurs et des appels assez longs.** Le processeur est alors à la moitié de sa limite sur chacun.
- Avec des appels de 30 s, les deux serveurs saturent (107 et 110 %) et presque la moitié des visiteurs perdent leur connexion.
- La mémoire ne manque dans aucun essai.

### Un défaut trouvé

Une première série, avec tout le monde arrivé en 20 s, a montré un défaut : une image refusée remettait le compte des images sûres à zéro, donc le site en envoyait encore plus à un serveur déjà débordé. À 130 visiteurs, 44 % seulement étaient analysées. Une absence de réponse n'efface plus le compte.

**Ces chiffres ne se comparent pas aux tableaux ci-dessus.** Le banc était bridé à 0,7 cœur par serveur, avec 2 processeurs visibles, réglé pour redonner 83 à 87 % à 70 visiteurs avec l'ancien script. Ce script ne remettait pas le compte à zéro après un refus, alors que le site le faisait : il était trop optimiste. L'ordinateur servait aussi à autre chose, et un même essai peut varier beaucoup près de la limite.

## Même adresse IP

70 visiteurs arrivés en 20 s derrière une seule adresse (opérateur mobile, école, café) : **aucun refus 429**. Les limites restent donc comme elles sont : 300 requêtes en 10 s au WAF, puis 600 par minute, et 60 par minute pour entrer ou ouvrir une connexion.

## Ce que le test a fait corriger

L'analyse calculait encore des images que l'application n'attendait plus. À 70 visiteurs, **la moitié des images étaient perdues** (262 analysées sur 516). Le service refuse maintenant tout de suite ce qu'il ne peut pas rendre à temps, et calcule avec un seul fil, qui coûte moins de processeur par image.

## Relais vidéo Cloudflare

Le site ne fixait aucun plafond : **1,78 Mbit/s par sens**, cinq fois plus que prévu. L'image est maintenant plafonnée à 320 kbit/s (`DEBIT_IMAGE_MAX`, dans `appel-video.ts` du site), soit **0,37 Mbit/s** avec le son. C'est le débit prévu au plan.

| | Sans plafond | Avec le plafond |
|---|---|---|
| Image reçue | 640 × 480, 30 images par seconde | la même taille et la même fluidité, un peu moins de détails |
| Un appel d'une heure | 1,6 Go | 0,33 Go |
| Gratuit chaque mois (1 000 Go) | environ 620 heures d'appel | environ 3 000 heures |
| Soit, à 20 minutes par personne et par jour | environ 125 visiteurs par jour | **environ 600 visiteurs par jour** |
| 900 visiteurs par jour | environ 7 200 Go, soit 310 $ par mois | environ 1 500 Go, soit 25 $ par mois |
| Forfait d'un visiteur, envoi et réception | 27 Mo par minute | 5,5 Mo par minute |

Mesuré entre deux vrais navigateurs Chromium, avec une image animée dessinée, pas une vraie caméra. Un visage qui bouge vite ou une pièce sombre peuvent perdre plus de détails.

## Crédits du processeur (AWS)

Un `t4g.small` ne garantit que 20 % de chacun de ses 2 processeurs. Il met le reste en réserve, 24 heures au plus.

- À 70 visiteurs sans interruption, la réserve pleine tient environ 7 heures (estimation).
- Ensuite, AWS ne ralentit pas le serveur par défaut (mode « unlimited »), mais facture 0,04 $ par processeur et par heure en plus, soit environ 0,05 $ par heure à cette charge ([AWS](https://aws.amazon.com/ec2/instance-types/t4/), lu le 29/12/2026).

## Limites de ces mesures

- Mac M4, et non un `t4g.small`. Toute la pile était bridée à 0,6 cœur (0,7 pour l'ADR 0028) et 1,7 Go, pour imiter ses 2 processeurs plus lents. Ce rapport est une **estimation** : les chiffres réels peuvent être différents.
- Images toutes identiques, analysées pour de vrai, à la cadence du site. WAF en blocage.
- Les arrivées sont étalées sur 13 à 20 s et chaque palier dure 40 à 60 s.
- La vidéo passe par Cloudflare, pas par le serveur : elle n'est pas simulée.

## Refaire le test

1. Lancer en local `docker-compose.prod.yml` avec `docker-compose.gratuit.yml`, un port local pour Caddy, `CORS_ALLOWED_ORIGINS` à cette adresse et les [clés d'essai de Turnstile](https://developers.cloudflare.com/turnstile/troubleshooting/testing/). `PROXY_PLAGE` contient le réseau de Docker, pour que chaque visiteur simulé ait sa propre adresse.
2. Brider les conteneurs, sinon l'ordinateur paraît bien plus rapide que le serveur.
3. Lancer le script. Le premier essai après un démarrage est toujours plus lent : ne pas le compter.

```bash
node outils/charge/essai-charge.mjs http://localhost:18080 --visiteurs=100 --duree=180 --appel=300 --arrivee=60
```

`--appel` est la durée moyenne d'un appel et `--arrivee` le temps que mettent les visiteurs à arriver, en secondes. `--signalements=20` finit 20 % des appels par un signalement pour nudité. `--ancienne-cadence` rejoue le site d'avant l'ADR 0028.

`--meme-ip` place tout le monde derrière une seule adresse. Le script refuse toute autre adresse que cet ordinateur.
