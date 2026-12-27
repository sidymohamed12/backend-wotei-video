# 0021. WAF sur le serveur, et serveur fermé derrière CloudFront

Statut : accepté pour le WAF ; proposé pour CloudFront, tant que Sidy n'a pas validé le changement d'adresse (27/12/2026).

## Contexte

Sidy veut un WAF et une protection contre les attaques par saturation, sans rien payer, avec trois règles :

1. le serveur ne doit pas être joignable depuis Internet ;
2. l'inspection du corps des requêtes ne doit pas être coupée pour gagner en vitesse ;
3. `X-Forwarded-For` ne doit pas être cru quand l'application est joignable sans passer par le proxy.

## Options

| Option | Coût | Limite |
|---|---|---|
| Cloudflare gratuit avec DuckDNS | 0 $ | impossible : il faut gérer le DNS du domaine, et `duckdns.org` ne nous appartient pas |
| Cloudflare gratuit avec un domaine acheté | environ 10 à 15 $ par an | écarté par Sidy |
| WAF Coraza dans Caddy, avec DuckDNS | 0 $ | l'adresse IP du serveur reste publique : la règle 1 n'est pas tenue |
| **Coraza, et CloudFront avec une origine VPC** | 0 $ sous 1 To et 10 millions de requêtes par mois | l'adresse publique devient `….cloudfront.net` |
| Forfait gratuit de CloudFront | 0 $ | n'annonce pas les origines privées, réservées aux forfaits payants |

## Décision

- Coraza et les règles OWASP sont compilés dans Caddy (`docker/caddy-waf`), versions fixées.
- Le corps est toujours inspecté. Au-delà de 2 Mo, il est refusé, jamais lu à moitié.
- Une image JPEG n'est pas du texte : la lire comme tel bloque de vraies images. Sur la seule route des images, son corps est inspecté tel quel et doit commencer comme un JPEG.
- Le WAF démarre en observation (`DetectionOnly`), puis passe en blocage (`On`).
- `X-Forwarded-For` est vérifié deux fois : Caddy ne le croit que depuis `PROXY_PLAGE`, puis l'application ne le croit que depuis Caddy, dont l'adresse est fixe. Par défaut, personne n'est cru.
- Le port 80 coupe toute connexion qui ne vient pas de `PROXY_PLAGE`.
- Le pare-feu AWS n'accepte ensuite que CloudFront. Le WAF payant d'AWS reste désactivé.

## Conséquences

- Tant que DuckDNS mène au serveur, la règle 1 n'est pas tenue.
- Avec CloudFront, la connexion est chiffrée du visiteur à CloudFront. Le dernier trajet se fait en HTTP, dans le réseau privé d'AWS.
- Le WAF lit l'ouverture d'un WebSocket, pas les messages qui suivent : l'application les vérifie elle-même.
- La vidéo passe par le relais Cloudflare, jamais par le serveur ni par le WAF.
- Une fausse alerte peut gêner un vrai visiteur : lire les journaux avant de passer en blocage.
- Caddy occupe environ 80 Mo de mémoire, mesurés en local.
- La version payante (`docker/caddy`) n'a pas encore le WAF.
