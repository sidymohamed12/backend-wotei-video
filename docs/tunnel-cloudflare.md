# Cacher le serveur derrière un tunnel Cloudflare

Raisons de ce choix : [ADR 0024](adr/0024-tunnel-cloudflare.md). **Ne jamais écrire l'adresse IP du serveur ni le jeton du tunnel dans un document, une capture ou une PR.**

```mermaid
flowchart LR
  V[Visiteur] -->|HTTPS, jokko.live| CF[Cloudflare]
  T[Conteneur tunnel] -->|connexion sortante, port 7844| CF
  T -->|port 8081, réseau Docker| C[Caddy et WAF]
  C --> A[Site et API]
  X[Accès direct au serveur] -.->|ports fermés| F[Refusé]
```

## État

Préparé et essayé en local le 29/12/2026. **Rien n'est en ligne** : le DNS, le serveur et le pare-feu n'ont pas changé.

## Avant de commencer

- **Urgent, même sans tunnel :** OVHcloud attend depuis le 27/12/2026 que le propriétaire du domaine confirme son adresse e-mail (Noms de domaine > Opérations en cours). Sans réponse sous 15 jours, [le domaine est suspendu](https://docs.ovhcloud.com/fr/guides/web-cloud/domains/domain-verify-holder).
- Fusionner la PR de l'API dans `dev`, puis `preprod`. Le tunnel reste éteint : rien ne change pour les visiteurs.
- Mettre à jour la page Confidentialité du site : Cloudflare voit aussi passer le trafic du site, pas seulement l'anti-robot et la vidéo.
- Vérifier qui peut changer les serveurs DNS et DNSSEC de `jokko.live` chez OVHcloud : le propriétaire du compte, ou l'utilisateur de Sidy si sa politique le permet.

## Dans quel ordre

Le site reste joignable en direct jusqu'à l'étape 6. Un retour en arrière est simple jusque-là.

1. **Zone chez Cloudflare.** Ajouter `jokko.live`, formule gratuite. Comparer chaque ligne importée avec la zone OVHcloud : A de `jokko.live` et de `www`, les trois MX, le TXT SPF, `ftp`. Mettre les deux entrées A en « DNS only » pour l'instant.
2. **DNSSEC.** Le désactiver chez OVHcloud, puis attendre que la commande ne réponde plus rien, et encore une heure (durée de l'ancienne réponse en mémoire). **Changer les serveurs DNS avant rendrait le site introuvable.**

```bash
dig +short DS jokko.live
```

3. **Serveurs DNS.** Chez OVHcloud, remplacer les deux serveurs par ceux donnés par Cloudflare. Attendre que Cloudflare affiche la zone active. Le site marche comme avant.
4. **Réglages Cloudflare**, avant tout passage de trafic :
   - « Always Use HTTPS » activé : dans le tunnel, Caddy ne voit que du HTTP ;
   - « Email Address Obfuscation », « Rocket Loader » et l'ajout automatique de Web Analytics désactivés : ils modifient les pages, et la politique de sécurité du site bloquerait leurs scripts ;
   - « Bot Fight Mode » désactivé : il ne peut pas épargner l'API ni GitHub Actions.
5. **Tunnel.** Networking > Tunnels > Create a tunnel. Copier seulement le jeton, dans `.env.serveur` et dans `jokko/.env` sur le serveur :

```properties
COMPOSE_PROFILES=tunnel
TUNNEL_TOKEN=le jeton
PROXY_PLAGE=10.203.0.4/32
PROXY_ENTETE_IP=Cf-Connecting-Ip
API_DOMAINE=jokko.live
ADRESSE_DIRECTE=
ADRESSES_REDIRIGEES=www.jokko.live, http://www.jokko.live:8081, jokko-app.duckdns.org
```

   Sur le serveur, dans le dossier `jokko` :

```bash
sudo docker compose --env-file .env -f docker-compose.prod.yml -f docker-compose.gratuit.yml up -d --no-build --wait
```

   Quand Cloudflare affiche le tunnel « Healthy », ajouter deux routes « Published application », `jokko.live` et `www.jokko.live`, vers `http://caddy:8081`. Elles remplacent les deux entrées A : si Cloudflare signale une entrée existante, effacer l'entrée A et recommencer aussitôt.
6. **Vérifier par le tunnel**, avant de fermer : le site, un vrai appel entre deux téléphones, puis la section « Vérifier ». Garder cet état un jour ou deux.
7. **Fermer.** Dans `.env.serveur` et `jokko/.env`, puis relancer la commande de l'étape 5 :

```properties
ADRESSE_DIRECTE=http://ferme.invalid
ADRESSES_REDIRIGEES=http://www.jokko.live:8081
```

   Dans le groupe de sécurité AWS, supprimer les règles entrantes 80 et 443, en IPv4 et en IPv6. Garder SSH, limité à une seule adresse. Les sorties restent ouvertes.
8. **Effacer les traces.** Vider l'adresse dans DuckDNS, retirer l'ancien nom de Turnstile, puis changer l'adresse IP du serveur : l'actuelle est déjà connue. Le tunnel se reconnecte seul ; seule la commande SSH change.
9. **Réactiver DNSSEC** chez Cloudflare, et recopier l'enregistrement DS chez OVHcloud.

## Vérifier

`dig` ne doit montrer que des adresses de Cloudflare. Les deux dernières commandes, lancées depuis un autre réseau que celui du serveur, doivent échouer après l'étape 7.

```bash
dig +short jokko.live A
curl -I https://jokko.live
curl -I https://www.jokko.live
./outils/verifier-waf.sh https://jokko.live
curl -m 10 http://ADRESSE_IP
curl -k -m 10 https://ADRESSE_IP
```

`verifier-waf.sh` n'est conforme qu'avec `WAF_MODE=On`.

## Revenir en arrière

- Avant l'étape 7 : remettre les deux entrées A en « DNS only » chez Cloudflare. L'accès direct marche encore.
- Après : rouvrir 80 et 443, remettre les réglages de l'étape 5, puis les entrées A avec l'adresse actuelle du serveur.

## Contrôles faits en local le 29/12/2026

Vrai tunnel Cloudflare temporaire, vraie configuration de Caddy et du WAF en blocage, vrai site construit. **L'API était remplacée par un programme d'essai** qui montre ce qu'il reçoit.

| Contrôle | Résultat |
|---|---|
| Accès direct et tunnel en même temps, puis tunnel seul | conforme |
| Pages reçues par le tunnel | identiques aux fichiers du site |
| Adresse du visiteur | la vraie, jamais une adresse forgée |
| `verifier-waf.sh` à travers le tunnel | 16 contrôles sur 16 |
| Ports 80 et 443, une fois l'accès direct coupé dans Caddy | aucune réponse |
| WebSocket avec un message toutes les 10 s, comme JOKKO | ouvert pendant les 150 s de l'essai |
| WebSocket silencieux | coupé après 125 s |

**Pas essayé :** la zone `jokko.live` chez Cloudflare, un tunnel avec jeton, le pare-feu AWS, l'entrée avec Turnstile et un vrai appel.

## Sources

- https://developers.cloudflare.com/tunnel/get-started/
- https://developers.cloudflare.com/dns/zone-setups/full-setup/setup/
- https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/configure-tunnels/tunnel-with-firewall/
- https://developers.cloudflare.com/fundamentals/reference/http-headers/
- https://developers.cloudflare.com/network/websockets/
- https://developers.cloudflare.com/bots/get-started/bot-fight-mode/
