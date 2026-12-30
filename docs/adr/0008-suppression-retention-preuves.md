# 0008 — Suppression, rétention et preuves, agrégat par agrégat

## Statut

accepté (29/12/2026, une fois en ligne). Les preuves sont en base, pas dans un stockage objet. Avis du juriste requis avant la phase B : ces durées sont des propositions techniques, pas un avis juridique.

## Contexte

- La loi 2008-12 limite la conservation au nécessaire (art. 35) et prévoit des droits d'accès et de suppression (art. 62 à 69).
- Un juge peut ordonner la conservation de données pendant 2 ans (art. 90-8 du CPP, loi 2016-30, d'après une source secondaire). L'application à notre service de l'art. 39 de la loi 2018-28 reste à confirmer.
- Une image représentant un mineur relève des art. 431-34 et suivants du Code pénal (loi 2008-11).
- Avec des invités, la plupart des données sont **éphémères** par nature.

## Construit au 25/12/2026

Purges chaque nuit à 3 h 30 (`app.retention`) : visiteurs, rencontres (durée fixée par pays), signalements, sanctions, journal. Deux écarts avec le tableau :
- un signalement qui a mené à une sanction part avec elle, 90 jours après sa fin, et non 6 mois : on garde moins longtemps ;
- une preuve gelée n'est jamais effacée toute seule. Depuis le 29/12/2026, les preuves gelées sont listées dans l'administration avec leur date limite, 2 ans après la dernière décision. Un rappel part sur Telegram chaque lundi, dès un mois avant. L'administrateur garde la preuve 2 ans de plus ou lève le gel ; elle suit alors la suppression automatique.

Effacement à la demande (`DELETE /api/v1/acces/visiteurs/moi`, 29/12/2026) : supprime le visiteur, l'empreinte de son adresse IP et ses participations, ferme sa connexion et retire son cookie. Trois écarts avec le tableau :
- refusé pendant une suspension (`SUSPENSION_EN_COURS`) : effacer le cookie permettrait d'y échapper en changeant de réseau ;
- refusé tant que l'autre personne peut encore signaler, soit 10 minutes après la rencontre (`RENCONTRE_RECENTE`) : sinon, le signalement ne trouverait plus personne ;
- les signalements sans suite restent 30 jours, comme pour tout le monde.

Pas encore : journal de connexion, images.

## Décision proposée

| Données | Mode | Durée |
|---|---|---|
| Visiteur invité inactif, sans sanction ni preuve | **Suppression physique** par purge | 90 jours après la dernière visite |
| Visiteur qui demande l'effacement (`DELETE /moi`) | Suppression physique immédiate des données d'usage, sauf ce qui relève des 3 lignes « exception » ci-dessous | immédiat |
| Appareil (cookie) | Suppression physique avec le visiteur, sauf s'il porte une sanction en cours | idem |
| Rencontres et participations (métadonnées seulement) | Suppression physique | 6 mois |
| Chat texte | Redis seulement | 15 minutes, sauf joint à un signalement |
| Images d'échantillonnage | Jamais stockées | supprimées dès l'analyse, **sans échantillon d'audit** |
| Captures d'un signalement pour nudité ([ADR 0028](0028-verification-debut-appel-et-signalement.md)) | Jamais stockées. En mémoire du navigateur jusqu'au signalement | supprimées dès l'analyse. Seule une note d'au moins 0,6 est gardée, avec le signalement |
| Journal de connexion (IP chiffrée, **port source**, horodatage, visiteur) | Suppression physique | 12 mois (24 si le juriste le confirme). Le port source est indispensable derrière le CGNAT |
| Signalement sans suite | Suppression physique (avec ses preuves) | 30 jours |
| Signalement ayant mené à une sanction | Suppression physique | fin de la sanction + 6 mois |
| **Exception** : preuves sous **gel** (motifs `MINEUR` et `CHANTAGE`, ou gel posé par Sidy) | Conservées | jusqu'à la levée par Sidy ou réquisition, 2 ans au plus sans levée, puis réexamen |
| **Exception** : sanctions et historique de graduation | Conservés | 90 jours après la fin de la sanction |
| **Exception** : invitations (phase A) | Suppression physique | 30 jours après expiration |

Aucune table n'a de suppression logique (`deleted_at`) : aucun agrégat n'a besoin d'être restauré.

Préparation de la phase B : quand l'estimation d'âge arrivera, son résultat seul sera conservé, jamais le selfie. Ce sera une nouvelle décision à acter.

**Preuves** :
- bucket S3 privé, chiffrement côté serveur et chiffrement applicatif ;
- empreinte SHA-256 ;
- lecture par l'administrateur seulement, par une URL présignée de 5 minutes ;
- chaque accès est inscrit dans `journal_admin`.

## Conséquences

- Les purges sont des tâches ShedLock idempotentes qui travaillent par lots de 1 000. Les durées sont paramétrables (`app.retention.*`).
- Tests à écrire :
  - une purge rejouée ne change rien ;
  - une preuve gelée n'est jamais supprimée ;
  - une sanction en cours survit à l'effacement du visiteur ;
  - la politique de confidentialité reprend ce tableau.

## Sources

- Loi 2008-12 : https://www.wipo.int/edocs/lexdocs/laws/fr/sn/sn009fr.pdf (officiel, consultée le 25/12/2026).
- Loi 2008-11 : https://www.vie-publique.sn/documents/7547/loi-n-2008-11-du-25-janvier-2008-relative-a-la-cybercriminalite (officiel).
- Conservation (lois 2018-28 et 2016-30) : profil juridique du Conseil de l'Europe, https://rm.coe.int/octocom-profil-juridique-legal-profile-senegal-fr/16809fb35a (officiel). L'avis trimestriel de la CDP n° 03-2021, cité par la recherche, n'a **pas été ouvert**.
