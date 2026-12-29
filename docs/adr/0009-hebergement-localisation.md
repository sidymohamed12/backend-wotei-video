# 0009 — Hébergement : un VPS OVHcloud en France sous Docker Compose, front statique sur CDN

## Statut

**remplacé** : un serveur AWS à Stockholm, région donnée au plan gratuit ([déploiement gratuit](../deploiement-gratuit.md)), avec le site et l'API au même endroit, sans OVHcloud ni Netlify. L'avis du juriste sur le transfert hors du Sénégal reste requis avant la phase B.

## Contexte

La charge est faible : au plus 900 utilisateurs par jour, environ 70 sockets au pic et environ 0,25 image par seconde au pic pour le service Python. Le service est ouvert **24 h sur 24**. Un seul développeur s'en occupe. Pour transférer des données hors du Sénégal, la loi 2008-12 exige un niveau de protection suffisant dans le pays d'accueil et une information préalable de la CDP (art. 49), ou une autorisation de la CDP (art. 51).

## Options

| Option | Avantages | Coûts et risques |
|---|---|---|
| **A. OVHcloud, VPS en France** | Trafic illimité annoncé, anti-DDoS inclus, prix bas, juridiction UE | Pas en Afrique : latence Dakar ↔ France estimée entre 80 et 120 ms (**non mesurée**), sans effet sur le média relayé par Cloudflare |
| B. Hetzner (Allemagne, Finlande) | Prix bas, 20 To inclus | Plus loin de Dakar |
| C. Hébergement à Dakar (colocation Sonatel, PAIX, AWS Wavelength Dakar) | Proximité, souveraineté | Tarifs non publics, plus cher, aucune offre en libre-service vérifiée |

## Décision

**A.** **Un seul VPS** (4 à 8 vCPU, 8 à 16 Go de RAM) fait tourner sous `docker-compose.prod.yml` :
- Caddy (TLS) ;
- l'application Spring Boot ;
- le service Python `analyse-media`, sur le réseau interne seulement, sans port publié ;
- PostgreSQL 19 ;
- Redis 8.x.

Exploitation :
- sauvegarde PostgreSQL chiffrée chaque nuit vers le stockage objet OVH d'une autre région, avec un test de restauration chaque mois ;
- front Angular sur CDN : Netlify, la convention de `angular-sidy`, avec l'offre gratuite ;
- **ni Kubernetes ni réplication** : à ce volume, une seule machine suffit largement, et une panne de quelques minutes ne coupe pas les appels en cours (ADR 0002).

La licence de Redis 8 laisse le choix entre RSALv2, SSPLv1 et AGPLv3 ; l'utiliser sans modification n'impose aucune obligation. Valkey (BSD) peut le remplacer si besoin.

## Conséquences

- Tâche de mesure en phase A : RTT réel depuis Orange, Free/Yas et Expresso, vers OVH et vers les relais Cloudflare.
- Sous-traitants hors du Sénégal, à déclarer avant la phase B :
  - OVH (France) ;
  - Cloudflare (TURN, Turnstile) ;
  - Google (connexion facultative) ;
  - Netlify (front).
- Le rapatriement au Sénégal reste possible sans réécriture : il n'y a que du Docker Compose et du stockage compatible S3.
- Le Sénégal a déjà coupé les données mobiles (en 2023 et en février 2024). Aucune parade technique raisonnable : le front affiche un état « hors ligne » propre.

## Sources

- OVHcloud VPS, trafic illimité : https://www.ovhcloud.com/fr/vps/ (officiel, consulté le 25/12/2026). Les prix détaillés ne figuraient que dans des extraits de recherche, **à reconfirmer dans le configurateur**.
- PostgreSQL 19, supporté jusqu'au 19/11/2031 : https://www.postgresql.org/support/versioning/ (officiel, consulté le 25/12/2026).
- Licences de Redis 8 : https://redis.io/legal/licenses/ (officiel).
- AWS Wavelength Dakar : https://aws.amazon.com/about-aws/whats-new/2025/04/aws-wavelength-zone-dakar (16/04/2025, officiel).
- Coupures d'Internet en 2024 : https://pulse.internetsociety.org/shutdowns/senegal-into-presidential-elections (Internet Society).
