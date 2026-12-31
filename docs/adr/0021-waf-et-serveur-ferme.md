# 0021. WAF sur le serveur, adresse DuckDNS gardée

Statut : accepté (27/12/2026). Sidy garde `jokko-app.duckdns.org`, plus facile à taper : CloudFront n'est pas mis en place. L'adresse a changé ensuite : [ADR 0023](0023-domaine-jokko-live.md).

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
| **WAF Coraza dans Caddy, avec DuckDNS** | 0 $ | l'adresse IP du serveur reste publique : la règle 1 n'est pas tenue |
| Coraza, et CloudFront avec une origine VPC | 0 $ sous 1 To et 10 millions de requêtes par mois | écarté par Sidy : l'adresse publique devient `….cloudfront.net` |
| Forfait gratuit de CloudFront | 0 $ | n'annonce pas les origines privées, réservées aux forfaits payants |

## Décision

- Coraza et les règles OWASP sont compilés dans Caddy (`docker/caddy-waf`), versions fixées.
- Le corps est toujours inspecté. Au-delà de 2 Mo, il est refusé, jamais lu à moitié.
- Une image JPEG n'est pas du texte : la lire comme tel bloque de vraies images. Sur la seule route des images, son corps est inspecté tel quel et doit commencer comme un JPEG.
- Le WAF démarre en observation (`DetectionOnly`), puis passe en blocage (`On`), valeur par défaut depuis le 31/12/2026.
- `X-Forwarded-For` est vérifié deux fois : Caddy ne le croit que depuis `PROXY_PLAGE`, puis l'application ne le croit que depuis Caddy, dont l'adresse est fixe. Par défaut, personne n'est cru.
- Caddy limite chaque adresse IP à 300 requêtes en 10 secondes, site et API ensemble, avant le WAF. En IPv6, c'est chaque réseau /64.
- Caddy coupe les connexions lentes : 10 s pour les en-têtes, 30 s pour le corps. Un WebSocket ouvert n'est pas concerné.
- Le journal du WAF est gardé 14 jours au plus, dans un volume à part (31/12/2026). Avant, il disparaissait à chaque mise en ligne, et il était impossible de juger les fausses alertes.
- Le module de limite est fixé à un commit : sa dernière version publiée, `v0.1.0`, ignore en silence le regroupement IPv6.
- Le port 80 ne sert qu'à passer en HTTPS. Le reste y est coupé, sauf depuis `PROXY_PLAGE`, vide aujourd'hui.
- Le projet reste prêt pour un proxy devant le serveur, CloudFront ou un domaine acheté chez Cloudflare.

## Conséquences

- **La règle 1 n'est pas tenue** : DuckDNS publie l'adresse IP du serveur, joignable sur les ports 80 et 443. La tenir en gardant un nom facile demande un domaine acheté.
- **Pas de vraie protection contre un DDoS** lancé depuis des milliers d'adresses : Caddy tourne sur le serveur attaqué. Il reste la protection réseau incluse par AWS, et les limites ci-dessus contre un abus venu de quelques machines.
- Le WAF lit l'ouverture d'un WebSocket, pas les messages qui suivent : l'application les vérifie elle-même.
- La vidéo passe par le relais Cloudflare, jamais par le serveur ni par le WAF.
- Une fausse alerte peut gêner un vrai visiteur : lire les journaux avant de passer en blocage.
- Caddy occupe environ 80 Mo de mémoire, mesurés en local.
- Les deux installations partagent les mêmes règles, rangées dans l'image `docker/caddy-waf` (`serveur.caddy` et `protection.caddy`) : une correction vaut pour les deux.
