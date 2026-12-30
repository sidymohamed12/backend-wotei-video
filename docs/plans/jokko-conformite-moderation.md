# Protection des mineurs, modération automatique et cadre juridique sénégalais

Annexe de `docs/plans/jokko-mvp.md`. **Ce document n'est pas un avis juridique.** Les points marqués **[JURISTE]** sont à confirmer par un juriste en droit du numérique sénégalais. Recherches faites le 25/12/2026.

## 1. Le risque, en clair

Un vidéo-chat aléatoire entre inconnus présente trois dangers majeurs :
- un adulte s'exhibe devant une personne qui n'a rien demandé, éventuellement mineure ;
- un adulte repère un mineur et l'attire ailleurs (grooming) ;
- un utilisateur enregistre l'écran de l'autre pour le faire chanter (sextorsion).

OmeTV, le format de référence du projet, réserve son service aux adultes, interdit la nudité et l'usage de logiciels tiers, et joint à chaque plainte une capture d'écran et les messages échangés.

Sans vérification d'âge, **rien n'empêche un mineur d'entrer** : il suffit de cocher une case. Sans modérateurs, **personne ne voit** ce que les filtres automatiques laissent passer. Si le service ouvre au public, des mineurs se présenteront, et les sanctions se contournent en vidant ses cookies. C'est un risque pénal et humain réel (loi 2008-11, §4), et pas seulement un risque d'image.

## 2. Deux phases, et une porte entre elles (recommandation de l'architecte, **non décidée par Sidy**)

### Phase A : développement et bêta fermée sur invitation

- **Participants** : seulement des adultes que Sidy connaît, qui entrent avec un **code d'invitation** (`app.acces.mode=INVITATION`, ADR 0006). Un code peut être à usage unique ou limité à N usages, et il a une date d'expiration.
- **Ce qui peut démarrer avec les choix actuels** : accès invité, case 18 ans, sanctions automatiques, détection de nudité par le service Python, aucun modérateur, aucune vérification d'âge.
- **But** : mesurer la latence, le taux de relais et les performances sur des téléphones réels, puis calibrer le flou et les seuils.

### Phase B : ouverture au public, **bloquée tant que ces points ne sont pas en place**

| # | Condition | Pourquoi |
|---|---|---|
| B1 | **Vérification d'âge réelle** : estimation par selfie dans le service Python, ou par un prestataire, avec un recours par pièce d'identité | La case ne vérifie rien. Sans cette vérification, des mineurs entreront à coup sûr |
| B2 | **Une personne désignée qui traite les alertes graves** (`MINEUR`, `CHANTAGE`) dans un délai annoncé. Ce peut être Sidy, mais c'est un engagement | Un mineur en danger ne peut pas attendre une expiration automatique |
| B3 | **Détection de nudité testée** : faux positifs et faux négatifs mesurés sur des peaux foncées, en lumière faible | Un modèle biaisé laisse passer des abus, ou sanctionne à tort |
| B4 | **Formalités auprès de la CDP** : déclaration (loi 2008-12, art. 18), autorisation pour la biométrie liée à B1 (art. 20), information sur les transferts hors du Sénégal (art. 49) **[JURISTE]** | Obligation légale. La CDP a 2 mois pour répondre (art. 23) |
| B5 | **Avis du juriste** sur les points [JURISTE] du §4, et procédure d'escalade écrite (DSC, CAPE / IWF) | Cadre pénal des preuves et des signalements |
| B6 | Ancrage des sanctions plus solide qu'un cookie : téléphone par SMS, ou lien obligatoire avec un âge vérifié | Sinon, un invité sanctionné revient en quelques secondes |
| B7 | Revue `security-reviewer`, puis `pentest-actif` sur la préproduction | Sécurité |

## 3. Dispositifs prévus dès la phase A

Les règles complètes sont dans l'ADR 0007 et le flux `jokko-signalement-sanction.md`.

- **Flou** : la vidéo reçue reste floutée **tant qu'aucune image n'a été jugée sûre**. Si l'analyse sur l'appareil échoue, on demande un verdict au serveur. S'il ne répond pas non plus, le flou reste et un bouton « Afficher quand même » apparaît. **Après 3 images sûres, plus rien n'est vérifié sans signalement** ([ADR 0028](../adr/0028-verification-debut-appel-et-signalement.md)) : une nudité montrée plus tard n'est ni cachée ni coupée toute seule.
- **Signalement** : il coupe toujours l'appel. Les deux personnes peuvent se recroiser ([ADR 0020](../adr/0020-se-recroiser.md)). Il n'entraîne **jamais à lui seul** une suspension.
- **Sanctions automatiques** :
  - déclencheurs : nudité détectée par le serveur sur une image venant d'un rapporteur fiable (R1), ou 3 rapporteurs fiables distincts en 24 h (R2) ;
  - durées : 24 h, puis 7 jours, puis 30 jours en cas de récidive ;
  - pas de bannissement définitif ;
  - une contestation possible par sanction, traitée par Sidy.
- **Ce qu'on ne collecte jamais** :
  - aucune donnée sur l'orientation ni sur la vie sexuelle (données sensibles, art. 40 de la loi 2008-12, et risque pénal pour les utilisateurs au Sénégal, **à confirmer [JURISTE]**) ;
  - aucun selfie ;
  - aucun flux vidéo ;
  - aucune image analysée sans suite.

## 4. Cadre juridique (état au 25/12/2026)

| Texte | Ce qui nous concerne | État de la vérification |
|---|---|---|
| **Loi 2008-12** (données personnelles) et décret 2008-721 | Déclaration (art. 18). Autorisation pour la biométrie (art. 20), donc pour la phase B. Données sensibles (art. 40). Durée de conservation (art. 35). Transferts (art. 49 à 51). Sous-traitants et sécurité (art. 38, 39, 71). Droits d'accès et de suppression (art. 62 à 69). Amendes jusqu'à 100 M FCFA (art. 30) | Texte lu (WIPO Lex). Une réforme est en projet depuis 2019, mise à jour en 2024, **non adoptée** d'après les sources. La CDP a durci ses contrôles en novembre 2026 (presse). **[JURISTE] : confirmer l'état fin 2026** |
| **Loi 2008-11** (cybercriminalité) | Pornographie infantile, art. 431-34 à 431-37 du Code pénal, 5 à 10 ans d'emprisonnement selon le résumé de l'Assemblée nationale | Confirmée (Assemblée nationale, Conseil de l'Europe). Le Code pénal a été réformé depuis : **version en vigueur à vérifier [JURISTE]**. Conserver des preuves qui représentent un mineur exige une procédure validée |
| **Loi 2016-30** (CPP) et **loi 2018-28** (communications électroniques) | Injonction de conservation pendant 2 ans (art. 90-8). Obligations de conservation des « fournisseurs de services » (art. 39 et suivants) | Source secondaire. **Applicabilité à confirmer [JURISTE]** |
| **Loi 2026-09** (CNRM) | Régulation étendue aux plateformes numériques. Suspension de contenus illicites. Amendes de 500 000 à 100 M FCFA, ou 2 % du chiffre d'affaires local pour les plateformes internationales | Presse seulement. **Le vidéo-chat 1-à-1 entre-t-il dans le champ ? [JURISTE]** |
| **Code de la famille**, art. 276 | Majorité à 18 ans | Source doctrinale, à confirmer [JURISTE] |
| Identification des SIM (ARTP) | Pièce d'identité obligatoire, 3 SIM au plus par opérateur : utile pour l'ancrage B6 | Presse, 2025 |

**Canaux de signalement aux autorités**, à inscrire dans la procédure B5 :
- plateforme de la DSC, https://signalementcyber.dgpn.sn/, lancée le 12/02/2026. D'après la presse, un signalement ne vaut pas plainte ;
- portail IWF / CAPE pour les images d'abus sexuels sur des enfants (ouvert en 2020, **fonctionnement actuel à vérifier**) ;
- NCMEC CyberTipline : inscription volontaire possible pour un fournisseur non américain (conditions non confirmées).

## 5. Langues

L'interface est en français et en anglais. Les règles d'usage sont écrites simplement, sur le modèle des règles d'OmeTV : pas de nudité, visage visible, pas de spam ni de liens, pas de logiciels tiers.

## Sources

- Règles et FAQ d'OmeTV : https://ome.tv/rules/ et https://ome.tv/faq/ (consultées le 25/12/2026).
- Loi 2008-12 : https://www.wipo.int/edocs/lexdocs/laws/fr/sn/sn009fr.pdf (officiel).
- Réforme : https://letechobservateur.sn/mise-a-niveau-du-projet-de-loi-sur-la-protection-des-donnees-personnelles-une-avancee-majeure-pour-le-cadre-legal-senegalais/ (presse, 03/10/2024).
- Contrôles de la CDP : https://fr.allafrica.com/stories/202611240540.html (presse, 24/11/2026).
- Loi 2008-11 : https://www.vie-publique.sn/documents/7547/loi-n-2008-11-du-25-janvier-2008-relative-a-la-cybercriminalite et https://www.coe.int/fr/web/octopus/country-wiki-ap/-/asset_publisher/CmDb7M4RGb4Z/content/senegal (officiels).
- Conservation : https://rm.coe.int/octocom-profil-juridique-legal-profile-senegal-fr/16809fb35a (officiel).
- Loi 2026-09 : https://www.seneweb.com/en/news/Economie/tiktok-web-tv-reseaux-sociaux-la-regulation-senegalaise-face-a-la-nouvelle-economie-de-lattention_n_501119.html et https://www.osiris.sn/conseil-national-de-regulation-des-medias-le-texte-adopte-par-les-deputes-mardi.html (presse, 2026).
- DSC : https://www.dakaractu.com/Cybercriminalite-et-protection-des-enfants-la-Police-lance-sa-plateforme-nationale-de-signalement-en-ligne_a269135.html (presse, 02/2026).
- IWF : https://www.iwf.org.uk/news-media/news/safe-and-anonymous-way-for-senegalese-people-to-report-abuse (officiel).
- NCMEC : https://www.missingkids.org/cybertiplinedata (officiel).
- SIM : https://www.osiris.sn/identification-des-cartes-sim-l-artp-fixe-la-date-limite-au-31-mars-2025.html (presse).
- Majorité : https://www.memoireonline.com/07/10/3620/La-dignite-de-lenfant.html (doctrine).
