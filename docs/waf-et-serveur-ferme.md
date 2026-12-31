# WAF, et fermeture du serveur en option

Raisons de ces choix : [ADR 0021](adr/0021-waf-et-serveur-ferme.md). **Ne jamais écrire l'adresse IP du serveur dans un document, une capture ou une PR.**

```mermaid
flowchart LR
  V[Visiteur] -->|HTTPS, jokko.live| W[Caddy et WAF]
  W -->|requête normale| A[Application]
  W -.->|attaque reconnue| B[Refusée, 403]
```

## État

| Partie | État |
|---|---|
| WAF, inspection du corps, contrôle de `X-Forwarded-For` | dans le projet, vérifiés en local |
| Mise en ligne du WAF | en ligne depuis le 27/12/2026 |
| Passage en blocage | décidé après lecture du journal le 31/12/2026. Actif dès que cette version est dans `preprod` |
| Installation payante | même WAF, mêmes limites |
| Adresse IP du serveur cachée | non : la zone DNS la publie. Préparé : [tunnel Cloudflare](tunnel-cloudflare.md) |
| CloudFront et fermeture du serveur | écarté le 27/12/2026 pour garder une adresse facile à taper ; partie 3 jamais essayée |

## Réglages

Dans `.env.serveur`, puis relancer `outils/serveur-gratuit.sh`.

| Variable | Rôle | Par défaut |
|---|---|---|
| `WAF_MODE` | `On` bloque, `DetectionOnly` note sans bloquer | `On` |
| `LIMITE_PAR_IP` | requêtes acceptées par adresse IP en 10 secondes, site et API ensemble. Au-delà : erreur 429 | `300` |
| `PROXY_PLAGE` | plages d'où arrive le proxy, séparées par des espaces. **Jamais `0.0.0.0/0`** | vide : aucun proxy n'est cru |
| `PROXY_ENTETE_IP` | en-tête où ce proxy écrit l'adresse du visiteur | `X-Forwarded-For` |
| `ADRESSES_REDIRIGEES` | autres adresses renvoyées vers `API_DOMAINE`, séparées par une virgule et une espace | vide : aucune |
| `ADRESSE_DIRECTE` | adresse servie sans proxy ; `http://ferme.invalid` pour la couper | `API_DOMAINE` |

## Contre les abus

| Protection | Où | Réglage |
|---|---|---|
| Requêtes par adresse IP | Caddy, avant le WAF | 300 en 10 s, site et API |
| Requêtes par adresse IP | API | 600 par minute, 60 sur les routes sensibles |
| Connexions lentes | Caddy | 10 s pour les en-têtes, 30 s pour le corps, 2 min pour la réponse |
| Connexions à la base | HikariCP | 10 au plus (`DB_POOL_MAX_SIZE`) |
| Attaques réseau courantes | AWS Shield Standard | inclus, rien à régler |

Contre un DDoS lancé depuis des milliers d'adresses, cela ne suffit pas : il faut un proxy hors du serveur. Des abonnés mobiles partagent souvent la même adresse : si de vrais visiteurs reçoivent des erreurs 429, augmenter `LIMITE_PAR_IP`.

## 1. Mettre le WAF en ligne

1. Fusionner la PR dans `dev`, puis `dev` dans `preprod`. GitHub construit Caddy avec le WAF, et le serveur l'installe. Caddy et l'application redémarrent : les appels en cours sont coupés un court moment.
2. Laisser le WAF observer quelques jours, puis lire ce qu'il aurait bloqué :

```bash
./outils/lire-waf.sh ubuntu@ADRESSE_IP ~/.ssh/jokko
```

Le résumé se fait sur le serveur : ni les adresses IP des visiteurs, ni leurs textes n'en sortent. Il couvre tout ce qui est gardé, mises en ligne comprises.

| Ce que dit le résumé | Que faire |
|---|---|
| Seulement « Autres adresses » (`/wp-login.php`, `/.env`…) | des robots : passer en blocage |
| Une vraie route, avec des règles `941…`, `942…`, `932…` | sans doute une attaque. Comparer avec ce que cette route reçoit d'habitude |
| `/api/v1/sanctions/{id}/contestations` | un visiteur a pu écrire un texte qui ressemble à du code. Voir plus bas |
| `/api/v1/rencontres/{id}/images` | une vraie image refusée : ne pas passer en blocage, corriger la règle d'abord |

### Où est le journal

Dans le volume Docker `caddy-journaux`, à part des autres messages de Caddy : une mise en ligne ne l'efface pas.

| Limite | Valeur |
|---|---|
| Durée | 14 jours au plus : un fichier par jour, effacé après 13 jours |
| Taille | 30 fichiers de 10 Mo au plus, compressés sauf celui du jour |

Il contient l'adresse IP des visiteurs dont une requête a paru suspecte. La page de confidentialité doit donc annoncer ces 14 jours : **changer l'un oblige à changer l'autre** (`docker/caddy-waf/serveur.caddy`).

## 2. Passer en blocage

1. Le blocage est la valeur par défaut : la mise en ligne de cette version l'active. Si `WAF_MODE` est déjà écrit dans `.env.serveur`, y mettre `On`.
2. Vérifier, sur son propre site seulement :

```bash
./outils/verifier-waf.sh https://ADRESSE_DU_SITE
```

La dernière ligne doit être « Tout est conforme. » Faire aussi un vrai appel entre deux appareils. Si un vrai visiteur est bloqué, mettre `WAF_MODE=DetectionOnly` dans `.env.serveur` et relancer `outils/serveur-gratuit.sh`, puis chercher le numéro de la règle dans les journaux. **Ne pas couper l'inspection du corps** : corriger la règle, pour la seule route concernée.

### Ce que le journal a montré, du 29 au 31/12/2026

43 heures, 2 200 requêtes suspectes, 2 079 à bloquer. Pendant ce temps, 25 vraies rencontres, dont 12 de plus de 20 s.

| Où | À bloquer | Lecture |
|---|---|---|
| `/` | 73 | attaques PHP, SQL et Node.js |
| `/api/v1/` et `/ws/` | 12 | recherche de fichiers comme `.env` ou `.git/config` |
| Autres adresses | le reste | robots |
| Images, entrée, contestations | 0 | aucune vraie requête gênée |

Limite : peu de vrais visiteurs, et aucune contestation écrite dans la période. Les textes de contestation ont été essayés en local, voir plus bas. Relire le journal après les premiers jours de blocage.

## 3. En option : fermer le serveur derrière CloudFront

Écrit quand le site était à `jokko-app.duckdns.org`, qui ne peut pas mener à CloudFront. Avec `jokko.live`, l'adresse publique pourrait rester la même : étapes à revoir avant de s'en servir.

1. **Origine VPC.** CloudFront > Origines du VPC > Créer. Choisir l'instance `jokko`, IPv4, **HTTP uniquement**, port 80. Attendre « Déployé », jusqu'à 15 minutes.
2. **Pare-feu.** Dans le groupe de sécurité de l'instance, autoriser le port 80 depuis le groupe `CloudFront-VPCOrigins-Service-SG`. Garder pour l'instant les règles 80 et 443 ouvertes à tous.
3. **Distribution.** Un seul site web, à l'usage et non au forfait, avec l'origine VPC :
   - HTTP redirigé vers HTTPS ;
   - toutes les méthodes, dont POST et DELETE ;
   - cache `CachingDisabled`, requête `AllViewer` (nécessaire aux WebSockets et aux cookies) ;
   - protections AWS WAF **désactivées** : elles sont payantes, et Coraza fait ce travail.
4. **Plages du proxy.** Ouvrir l'adresse CloudFront, et regarder sur le serveur d'où viennent les connexions :

```bash
ssh -i ~/.ssh/jokko ubuntu@ADRESSE_IP 'sudo timeout 30 tcpdump -ni any "tcp dst port 80 and tcp[tcpflags] & tcp-syn != 0"'
```

   Mettre dans `PROXY_PLAGE` le sous-réseau privé si les adresses en font partie, sinon la liste AWS `com.amazonaws.global.cloudfront.origin-facing`. En cas d'erreur, le site ne répond pas, mais rien n'est exposé.
5. **Nouvelle adresse.**
   - `.env.serveur` : `API_DOMAINE=….cloudfront.net`, `ADRESSE_DIRECTE=jokko-app.duckdns.org`, `CORS_ALLOWED_ORIGINS` avec les deux adresses, séparées par une virgule ;
   - Turnstile : autoriser la nouvelle adresse ;
   - dépôt de l'API, Settings > Variables : `ADRESSE_SITE=https://….cloudfront.net` ;
   - dépôt du site : remplacer l'adresse dans `robots.txt`, `sitemap.xml`, `llms.txt` et `ci.yml`.
6. **Vérifier** un vrai appel entre deux téléphones par la nouvelle adresse, et `./outils/verifier-waf.sh`.
7. **Fermer.** Supprimer les règles 80 et 443 ouvertes à `0.0.0.0/0` et `::/0`. SSH reste limité à une seule adresse.
8. **Couper l'ancienne adresse** : `ADRESSE_DIRECTE=http://ferme.invalid`, retirer DuckDNS de `CORS_ALLOWED_ORIGINS`, puis effacer l'adresse IP dans DuckDNS.
9. Contrôler depuis un autre réseau. Les deux commandes doivent échouer :

```bash
curl -m 10 http://ADRESSE_IP
curl -k -m 10 https://ADRESSE_IP
```

Pour revenir en arrière : rouvrir 80 et 443, et remettre les anciennes valeurs.

## Contrôles faits en local le 29/12/2026, en blocage

| Contrôle | Résultat |
|---|---|
| `verifier-waf.sh` sur les deux installations | conforme |
| 53 textes de contestation et 53 notes d'administrateur, en français, anglais, portugais et arabe | 51 passent sur chaque route |
| Entrée, appel vidéo, analyse d'images par deux vrais navigateurs | rien n'est bloqué |
| 400 requêtes avec 400 adresses forgées, installation payante | comptées comme une seule adresse : 100 refusées |

Les deux textes refusés contiennent `sleep(8h)` et « ; echo ». Un visiteur a peu de chances d'écrire cela, donc aucune règle n'est coupée. Si le résumé en montre de vrais, retirer la seule règle en cause (`932235` ou `942160`), pour le seul champ `texte` de cette route.

## Contrôles faits en local le 27/12/2026

| Contrôle | Résultat |
|---|---|
| 5 requêtes normales et 11 attaques, dont 8 dans le corps | conforme |
| Entrée d'un visiteur, puis ouverture du WebSocket | acceptées |
| 150 images JPEG générées | aucune bloquée par le WAF |
| Adresse forgée, par le proxy, en direct, et droit sur l'application | jamais retenue |
| Port 80 sans passer par le proxy | connexion coupée |
| 400 requêtes d'une même adresse | 300 acceptées, 100 refusées ; un autre visiteur n'est pas gêné |
| En-têtes, puis corps envoyés au compte-gouttes | coupés à 10 s et à 30 s |
| WebSocket tenu plus longtemps que les délais | reste ouvert |

## Sources

- https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-vpc-origins.html
- https://aws.amazon.com/about-aws/whats-new/2026/05/amazon-cloudfront-websockets-vpc-origins/
- https://aws.amazon.com/cloudfront/pricing/pay-as-you-go/
- https://developers.cloudflare.com/dns/zone-setups/partial-setup/
- https://github.com/corazawaf/coraza-caddy
