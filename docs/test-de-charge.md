# Test de charge

Fait le 29/12/2026 sur une copie locale, jamais sur le vrai site. Script : [`outils/charge/essai-charge.mjs`](../outils/charge/essai-charge.mjs).

## Ce que le serveur supporte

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

- Mac M4, et non un `t4g.small`. Toute la pile était bridée à 0,6 cœur et 1,7 Go, pour imiter ses 2 processeurs plus lents. Ce rapport est une **estimation** : les chiffres réels peuvent être différents.
- Images toutes identiques, analysées pour de vrai, à la cadence du site. WAF en blocage.
- Les arrivées sont étalées sur 13 à 20 s et chaque palier dure 40 à 60 s.
- La vidéo passe par Cloudflare, pas par le serveur : elle n'est pas simulée.

## Refaire le test

1. Lancer en local `docker-compose.prod.yml` avec `docker-compose.gratuit.yml`, un port local pour Caddy, `CORS_ALLOWED_ORIGINS` à cette adresse et les [clés d'essai de Turnstile](https://developers.cloudflare.com/turnstile/troubleshooting/testing/). `PROXY_PLAGE` contient le réseau de Docker, pour que chaque visiteur simulé ait sa propre adresse.
2. Brider les conteneurs, sinon l'ordinateur paraît bien plus rapide que le serveur.
3. Lancer le script. Le premier essai après un démarrage est toujours plus lent : ne pas le compter.

```bash
node outils/charge/essai-charge.mjs http://localhost:18080 --visiteurs=70 --duree=60
```

`--meme-ip` place tout le monde derrière une seule adresse. Le script refuse toute autre adresse que cet ordinateur.
