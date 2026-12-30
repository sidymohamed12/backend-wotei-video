# Dimensionnement et coûts pour 900 utilisateurs par jour au maximum

Annexe de `docs/plans/jokko-mvp.md`.

**Estimations du 25/12/2026.** L'hébergement a changé (AWS, sans OVHcloud ni Netlify), et le débit vidéo a été mesuré et plafonné : voir le [test de charge](../test-de-charge.md).

- Le plafond de **900 utilisateurs actifs par jour** vient de Sidy.
- Les autres usages (minutes par jour, durée d'une rencontre, part de l'heure de pointe) sont des **hypothèses**.
- « Vérifié » : tarif lu sur une page officielle le 25/12/2026. « Estimé » : ordre de grandeur à confirmer.
- 1 € = 655,957 FCFA (parité fixe).

## 1. Hypothèses d'usage

| Paramètre | Valeur | Sensibilité |
|---|---|---|
| Utilisateurs actifs par jour (DAU) | **900** (plafond de Sidy) | — |
| Minutes en appel par DAU et par jour | 20 | variante à 40 |
| Durée moyenne d'une rencontre | 2 min | des « Suivant » rapides la raccourcissent |
| Part des minutes quotidiennes dans l'heure de pointe | 12 % (ouverture 24 h sur 24, soirée plus chargée) | facteur de pointe : 0,12 × 24 = **2,88** |
| Débit par sens | 0,35 Mbit/s (70 % standard à 0,43, 30 % économie à 0,18) | — |
| Volume d'un appel relayé, deux sens | 2 × 0,35 Mbit/s × 60 s = 42 Mbit = 5,25 Mo/min, + 10 % d'en-têtes TURN = **5,78 Mo/min** | — |

## 2. Volumes qui en découlent

| Grandeur | Formule | Résultat (variante à 40 min) |
|---|---|---|
| Minutes d'appel par mois | 900 × 20 × 30 / 2 | **270 000** (540 000) |
| Minutes-utilisateur par mois | 900 × 20 × 30 | 540 000 (1 080 000) |
| Rencontres par mois | 270 000 / 2 | 135 000, soit environ 4 500 par jour |
| Personnes en appel au pic | 900 × 20 × 0,12 / 60 | **36** (72) |
| Sockets au pic (file + appel) | environ 2 × 36 | environ 70 |
| Appariements par seconde au pic | 36 / 120 s | environ 0,3 |

Ces volumes sont faibles. **Une seule machine suffit très largement.**

## 3. Relais TURN : comparaison du pair à pair et du relais forcé (correction 6)

Formules :
- Go par mois = minutes d'appel × part relayée × 5,78 / 1 000 ;
- coût Cloudflare = max(0, Go − 1 000) × 0,05 $ (vérifié) ;
- débit moyen = Go × 8 000 / 2 592 000 s ;
- débit de pointe = débit moyen × 2,88.

| Mode | Part relayée | Go par mois | Coût Cloudflare | Débit moyen / pointe | IP visible par l'autre ? |
|---|---|---|---|---|---|
| P2P, hypothèse basse | 30 % | 468 | **0 $** | 1,4 / 4,2 Mbit/s | **oui**, pour 70 % des appels |
| P2P, hypothèse haute (CGNAT) | 50 % | 780 | **0 $** | 2,4 / 6,9 Mbit/s | oui, pour 50 % |
| **Relais forcé pour tous** | 100 % | **1 561** | **28 $** (environ 26 €) | 4,8 / 13,9 Mbit/s | **non** |
| Relais forcé, variante à 40 min | 100 % | 3 121 | 106 $ | 9,6 / 27,7 Mbit/s | non |
| coturn auto-hébergé (repli), relais forcé | 100 % | 1 561 | VPS de 5 à 10 € (estimé) | 14 Mbit/s en pointe | non |

**Recommandation : le relais forcé** (ADR 0002). Il ne coûte qu'environ 26 € par mois au maximum et masque l'IP de chaque invité. Le pair à pair ne se justifie que si la latence mesurée par le relais est mauvaise.

## 4. Data consommée par l'utilisateur

| Usage | Standard | Économie (défaut sur mobile) | Audio seul |
|---|---|---|---|
| Par minute d'appel | 5,25 Mo | 2,7 Mo | 0,45 Mo |
| 20 min par jour pendant 30 jours | 3,15 Go | 1,6 Go | 0,27 Go |
| Coût à 0,47-1,63 $ le Go (Statista 2023, **ancien**) | 1,5 à 5,1 $ | 0,8 à 2,6 $ | 0,1 à 0,4 $ |

Le relais ne change pas ce que paie l'utilisateur : il reçoit le même flux, qu'il soit relayé ou non.

## 5. Images pour la modération (correction 4 : chiffres alignés)

Tableau du plan d'origine. Tel que construit, tout est jugé par le serveur : environ 3 images par personne et par appel, soit 135 000 × 2 × 3 = **810 000 par mois** au volume maximal, plus 6 au plus par signalement pour nudité ([ADR 0028](../adr/0028-verification-debut-appel-et-signalement.md)).

| Grandeur | Formule | Par mois |
|---|---|---|
| Images analysées **sur les téléphones** | 540 000 min × 7 images/min (3 au début, puis 1 toutes les 10 s) | **3,78 M** (gratuit) |
| Images suspectes envoyées au serveur | 3,78 M × 5 % | 189 000 |
| Demandes de verdict (modèle local absent ou lent) | 135 000 rencontres × 2 récepteurs × 10 % | 27 000 |
| Preuves de signalement | 135 000 × 2 % signalées × 4 images | 10 800 |
| **Total serveur** | | **environ 227 000**, soit environ 0,09 image/s en moyenne et 0,25 au pic |

Coût selon l'option (ADR 0012) :
- **service Python interne** : 0 € de plus sur le VPS commun (environ 1 vCPU et 1,5 Go de RAM, estimé) ;
- Rekognition : environ 227 $ (barème 2021, à reconfirmer) ;
- Sightengine : environ 473 $ (99 $ + 187 000 × 0,002 $).

## 6. Synthèse mensuelle au maximum (900 utilisateurs par jour)

| Poste | À quoi il sert | Coût par mois |
|---|---|---|
| VPS OVH, 4 à 8 vCPU, 8 à 16 Go (estimé) | Fait tourner l'API, les WebSockets, l'appariement, le service Python, PostgreSQL et Redis | 20 à 40 € HT |
| Stockage objet OVH (estimé) | Sauvegardes de la base, dans une autre région, et preuves chiffrées des signalements | 1 à 5 € |
| Nom de domaine (estimé) | Adresse du site et certificats TLS | environ 1 € (10 à 15 € par an) |
| Cloudflare TURN (vérifié) | Relaie la vidéo de tous les appels pour cacher l'IP des visiteurs | 0 à 26 € (environ 98 € à 40 min par jour) |
| Netlify, offre gratuite | Héberge le front statique sur un CDN | 0 € |
| Turnstile, Google Identity (vérifié pour Turnstile) | Anti-robots à la création des invités, connexion facultative | 0 € |
| Alerte à Sidy (e-mail SMTP existant ou bot Telegram) | Prévient Sidy en cas d'alerte grave | 0 € (estimé) |
| Supervision (Uptime Kuma ou Actuator sur le même VPS) | Savoir si le service tourne | 0 € |
| **Total** | | **environ 25 à 75 € par mois** |

Il n'y a **ni modérateurs, ni vérification d'âge, ni SMS** dans ce total : Sidy les a exclus pour l'instant.

**Coûts ponctuels avant la phase B** (estimés, recommandés) :
- juriste du numérique sénégalais : de 1 000 à 3 000 € ;
- traduction et relecture en wolof : de 200 à 500 € ;
- prestataire ou modèle d'estimation d'âge : 0,02 à 0,10 $ par contrôle chez un prestataire (VerifEye, Didit, prix publics), ou 0 € avec un modèle dans le service Python, en plus du travail d'évaluation.

## 7. Seuils qui déclenchent un changement

| Signal mesuré | Seuil | Action |
|---|---|---|
| RTT par le relais au 75e centile | > 250 ms | Revenir au P2P avec relais facultatif, ou à coturn (ADR 0002 et 0003) |
| Facture TURN | > 50 € par mois | coturn sur un VPS (ADR 0003) |
| CPU du VPS au pic | > 60 % pendant 15 min | Passer au VPS supérieur, ou déplacer `analyse-media` sur un second VPS |
| Taux de sanctions annulées | > 10 % | Relever les seuils de l'ADR 0007 |

## 8. Recalcul si l'hypothèse change

Au-delà de 900 utilisateurs par jour, les volumes sont proportionnels : on multiplie les §2 à §5 par DAU / 900. Seul le coût TURN ne l'est pas, à cause des 1 000 Go offerts.

## 9. Suite : Afrique (à ne pas construire maintenant)

Ce qui est déjà prévu, pour peu de frais :
- `pays` ISO sur le visiteur et la rencontre ;
- table `politique_pays` (actif, langues, rétentions, contacts des autorités) ;
- files Redis déjà indexées par pays ;
- textes en i18n ;
- TURN anycast ;
- horaires en UTC.

**À ne pas construire avant d'en avoir besoin** :
- plusieurs régions d'hébergement ;
- partitionnement de Redis ;
- microservices ;
- Kubernetes ;
- SFU ;
- application native ;
- traductions au-delà du français, du wolof et de l'anglais ;
- résidence des données par pays.

Chaque nouveau pays demandera une vérification juridique propre.

## Sources

- Cloudflare TURN : https://developers.cloudflare.com/realtime/turn/faq/ et https://developers.cloudflare.com/realtime/pricing/ (officiel, 25/12/2026).
- Turnstile : https://developers.cloudflare.com/turnstile/plans/ (officiel, 25/12/2026).
- Rekognition : https://aws.amazon.com/about-aws/whats-new/2021/11/amazon-rekognition-pricing-apis (officiel, 2021).
- Sightengine : https://sightengine.com/pricing (officiel).
- Didit : https://didit.me/pricing/id-verification/ (officiel). VerifEye : https://realeyes.ai/pricing/ (vu en recherche, non ouvert).
- Prix de la data au Sénégal : https://statista.com/statistics/1272688/price-for-mobile-data-in-senegal (2023, tiers).
- OVHcloud VPS : https://www.ovhcloud.com/fr/vps/ (officiel, prix à reconfirmer).
