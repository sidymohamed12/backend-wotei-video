# 0003 — Fournisseur TURN : Cloudflare Realtime TURN, coturn en repli

## Statut

accepté (29/12/2026, une fois en ligne). Service **payant à l'usage** au-delà de 1 000 Go par mois, atteints vers 125 visiteurs par jour au débit actuel ([test de charge](../test-de-charge.md)).

## Contexte

Avec l'ADR 0002, 100 % des appels passent par un relais TURN, soit environ 1 561 Go par mois au volume maximal de 900 utilisateurs par jour. Le relais doit être proche de Dakar, ne rien demander à exploiter et coûter peu.

## Options

| Option | Avantages | Coûts et risques |
|---|---|---|
| **A. Cloudflare Realtime TURN** | Anycast (relais au centre le plus proche). STUN gratuit. Aucune exploitation. Environ 28 $ par mois au volume maximal | Fournisseur américain : transfert hors du Sénégal à déclarer pour la phase B. Relais en IPv4 seulement, pas de relais TCP. Point de présence à Dakar attesté en 2021, **non vérifié en 2026** |
| B. coturn auto-hébergé sur un VPS OVH en France | Coût quasi fixe, de 5 à 10 € par mois pour environ 14 Mbit/s en pointe | Relais en Europe, donc deux traversées Dakar-Europe. Correctifs de sécurité réguliers à appliquer (4.19.1 « Security fixes »), TLS sur 443, `denied-peer-ip` |
| C. coturn à Dakar (Sonatel, PAIX, AWS Wavelength) | Latence minimale | Prix non publics. À n'étudier que si la mesure l'exige |

## Décision

**A.** **B** sert de repli si Cloudflare déçoit sur la latence ou la disponibilité. Le changement est peu coûteux grâce au port `FournisseurIceServeursPort` et à ses adaptateurs `CloudflareTurnAdapter` et `CoturnRestAdapter`, servis par `GET /api/v1/rtc/ice-servers`. Les identifiants sont éphémères (TTL d'une heure, sous la limite de 48 h de Cloudflare).

## Conséquences

- Variables `.env.example` : `TURN_FOURNISSEUR`, `CLOUDFLARE_TURN_KEY_ID`, `CLOUDFLARE_TURN_API_TOKEN`, `COTURN_URLS`, `COTURN_SHARED_SECRET`, `TURN_CREDENTIAL_TTL`.
- Limite de 10 demandes d'identifiants par minute et par visiteur, pour éviter qu'un tiers utilise notre relais à nos frais. Alerte de budget sur le compte Cloudflare, par exemple à 20 $ par mois.

## Sources

- https://developers.cloudflare.com/realtime/turn/faq/ (modifiée le 18/12/2026, officiel) et https://developers.cloudflare.com/realtime/pricing/ (officiel), consultés le 25/12/2026.
- Dakar dans le réseau Cloudflare : https://www.cloudflare.com/press/press-releases/2021/cloudflare-grows-its-network-to-speed-up-and-secure-the-internet/ (13/09/2021, officiel, **ancien**).
- coturn 4.19.2 du 18/11/2026 et 4.19.1 du 16/11/2026 (« Security fixes ») : https://github.com/coturn/coturn/releases (officiel).
