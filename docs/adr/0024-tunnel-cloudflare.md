# 0024. Cacher l'adresse IP derrière un tunnel Cloudflare

Statut : proposé (29/12/2026). Préparé et essayé en local, rien n'est en ligne. Complète l'[ADR 0021](0021-waf-et-serveur-ferme.md) et l'[ADR 0023](0023-domaine-jokko-live.md).

## Contexte

La zone DNS publie l'adresse IP du serveur, et ses ports 80 et 443 sont ouverts à tous. La règle 1 de l'ADR 0021, un serveur injoignable depuis Internet, n'est pas tenue. Avec `jokko.live`, elle peut l'être.

## Options

| Option | Coût | Limite |
|---|---|---|
| **Cloudflare gratuit avec un tunnel** | 0 $ | la zone DNS quitte OVHcloud pour Cloudflare |
| Cloudflare gratuit sans tunnel | 0 $ | les ports restent ouverts, au moins à Cloudflare |
| CloudFront avec une origine VPC | environ 0,50 $ par mois pour Route 53, puis 0 $ sous 1 To et 10 millions de requêtes | la zone DNS part chez AWS, facturé au-delà, plus de réglages |

## Décision proposée

- Un conteneur `tunnel` appelle Cloudflare depuis le serveur. Aucun port n'est ouvert aux visiteurs. Il est éteint sans `COMPOSE_PROFILES=tunnel`.
- Il entre dans Caddy par le port 8081, jamais publié. Sur le port 80, Caddy le renverrait vers HTTPS sans fin pendant la transition, où l'accès direct et le tunnel marchent ensemble.
- L'adresse du visiteur est lue dans `Cf-Connecting-Ip` (`PROXY_ENTETE_IP`), et crue seulement depuis l'adresse fixe du conteneur (`PROXY_PLAGE=10.203.0.4/32`).
- Coraza, les limites et l'inspection du corps ne changent pas.

## Conséquences

- `jokko-app.duckdns.org` s'arrête : elle publie l'adresse IP et a besoin des ports ouverts.
- L'ancienne adresse IP est déjà connue : il faut en changer après la fermeture.
- Cloudflare déchiffre le trafic du site et de l'API, messages et images à analyser compris. La page Confidentialité doit le dire avant la bascule.
- Si Cloudflare ou le tunnel s'arrête, JOKKO aussi.
- Cloudflare peut couper un WebSocket lors de ses mises à jour, ou après 125 s de silence en local. Le ping de 10 s évite le second cas.
- La vidéo ne change pas : elle ne passe pas par le serveur.
