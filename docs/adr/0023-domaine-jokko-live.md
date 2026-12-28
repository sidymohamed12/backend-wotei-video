# 0023. Adresse publique jokko.live

Statut : accepté (28/12/2026). Remplace l'adresse DuckDNS gardée dans l'[ADR 0021](0021-waf-et-serveur-ferme.md) ; le WAF ne change pas.

## Contexte

Sidy dispose du nom `jokko.live`, géré chez OVHcloud. Jusqu'ici, JOKKO était à `jokko-app.duckdns.org`, un service gratuit et sans garantie.

## Décision

- `jokko.live` est la seule adresse du site et de l'API. Pas de `api.jokko.live` : le cookie du visiteur passe sans réglage de domaine.
- `www.jokko.live` et `jokko-app.duckdns.org` renvoient vers elle, avec la même page (`ADRESSES_REDIRIGEES`). Les liens déjà partagés restent valables.
- La zone DNS reste chez OVHcloud. Le certificat HTTPS est obtenu par Caddy, comme avant.

## Conséquences

- Le nom dépend de son renouvellement annuel.
- Les visiteurs connus sous l'ancienne adresse acceptent à nouveau les règles : un cookie appartient à une adresse.
- **L'adresse IP du serveur reste publique**, comme avec DuckDNS : la règle 1 de l'ADR 0021 n'est toujours pas tenue. Un domaine à nous permet maintenant de la tenir, avec Cloudflare gratuit ou CloudFront devant le serveur. Ce choix reste à faire.
