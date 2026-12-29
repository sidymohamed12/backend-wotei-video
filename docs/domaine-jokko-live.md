# Passer JOKKO sur jokko.live

Raisons de ce choix : [ADR 0023](adr/0023-domaine-jokko-live.md). **Ne jamais écrire l'adresse IP du serveur dans un document, une capture ou une PR.**

```mermaid
flowchart LR
  A[jokko.live] -->|zone DNS chez OVHcloud| C[Caddy, HTTPS et WAF]
  W[www.jokko.live] --> C
  D[jokko-app.duckdns.org] --> C
  C -->|jokko.live| S[Site et API]
  C -->|autres adresses : renvoi vers jokko.live| A
```

## État

Terminé le 29/12/2026. `https://jokko.live` répond ; `www.jokko.live` et `jokko-app.duckdns.org` y renvoient, avec la même page. Les étapes ci-dessous servent à refaire le changement pour un autre nom.

## Dans quel ordre

L'ordre compte : Caddy ne peut obtenir un certificat HTTPS que si l'adresse mène déjà au serveur, et les essais ratés sont limités.

1. **Zone DNS**, chez OVHcloud : Web Cloud > Noms de domaine > `jokko.live` > Zone DNS. Mettre l'adresse IP du serveur dans l'entrée A de `jokko.live` et dans celle de `www.jokko.live`. Ne pas toucher aux entrées MX, SPF et NS. Si OVHcloud répond « User not granted for this request », la politique de l'utilisateur doit contenir la ressource **zone DNS** `jokko.live`, en plus du nom de domaine : ce sont deux ressources différentes.
2. **Attendre** que les deux adresses mènent au serveur :

```bash
dig +short jokko.live A
```

3. **Turnstile**, chez Cloudflare : ajouter `jokko.live` aux noms d'hôte du widget, sans retirer l'ancien. Sans cela, personne ne peut entrer.
4. **Serveur, les deux adresses en même temps**, dans `.env.serveur` et dans `jokko/.env` sur le serveur :

```properties
API_DOMAINE=jokko.live
ADRESSE_DIRECTE=jokko.live, jokko-app.duckdns.org
CORS_ALLOWED_ORIGINS=https://jokko.live,https://jokko-app.duckdns.org
```

5. **Fusionner** les PR de l'API et du site dans `dev`, puis dans `preprod`. Le site annonce alors `https://jokko.live` aux moteurs de recherche.
6. **Une seule adresse**, une fois l'étape 5 en ligne :

```properties
API_DOMAINE=jokko.live
ADRESSE_DIRECTE=
ADRESSES_REDIRIGEES=www.jokko.live, jokko-app.duckdns.org
CORS_ALLOWED_ORIGINS=https://${API_DOMAINE}
```

Une même adresse ne doit pas être à la fois dans `ADRESSE_DIRECTE` et dans `ADRESSES_REDIRIGEES` : Caddy refuserait de démarrer. Garder aussi l'espace après chaque virgule, pour la même raison.

Après chaque changement de `jokko/.env`, sur le serveur, dans le dossier `jokko` :

```bash
sudo docker compose --env-file .env -f docker-compose.prod.yml -f docker-compose.gratuit.yml up -d --no-build --wait
```

L'application redémarre : les appels en cours sont coupés un court moment.

## Vérifier

```bash
curl -I https://jokko.live
curl -I https://www.jokko.live
curl -I https://jokko-app.duckdns.org
```

La première réponse doit être `200`, les deux autres `301` vers `https://jokko.live/`. Ensuite, faire un vrai appel entre deux téléphones.

## À savoir

- Le cookie d'un visiteur appartient à une adresse. En passant sur `jokko.live`, chacun accepte à nouveau les règles.
- Si l'adresse IP du serveur change, corriger les deux entrées A chez OVHcloud, et DuckDNS tant que l'ancienne adresse sert.
- Le nom se renouvelle chaque année chez OVHcloud. S'il expire, le site devient introuvable.

## Revenir en arrière

Remettre `API_DOMAINE=jokko-app.duckdns.org`, vider `ADRESSE_DIRECTE` et `ADRESSES_REDIRIGEES`, puis redémarrer. Garder `jokko-app.duckdns.org` dans Turnstile tant que ce retour doit rester possible.
