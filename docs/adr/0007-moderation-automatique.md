# 0007 — Modération automatique sans modérateurs : flou protecteur côté client, analyse serveur, sanctions graduées et protégées contre les faux rapporteurs

## Statut

**Remplacé en partie par l'[ADR 0016](0016-bannissement-par-adresse-ip.md) (26/12/2026)** : tout signalement compte, le bannissement suit l'adresse IP et sa durée est fixe.

**Remplacé en partie par l'[ADR 0028](0028-verification-debut-appel-et-signalement.md) (29/12/2026)** : les images ne sont vérifiées qu'au début de l'appel, puis après un signalement pour nudité.

accepté (29/12/2026, une fois en ligne) pour le reste.

**Construit au 25/12/2026** : R0, R2, graduation, rapporteur fiable et abusif, copie du chat, contestation et décision, alertes graves sur Telegram, purges. L'administrateur qui traite une alerte grave peut suspendre pour la durée la plus longue. L'analyse des images et R1 ont suivi. **Pas construit** : règle des « 2 signalements annulés », ancrage Google. Être invité ne suffit pas à être fiable, car les codes d'invitation sont partagés. Les réglages sont dans `app.moderation`.

## Contexte

- Il n'y a **pas de modérateurs** : toute décision ordinaire est automatique. Sidy n'intervient que sur une page d'administration minimale (contestations, alertes graves), et ce n'est pas une équipe de modération.
- Le média est chiffré de bout en bout et relayé (ADR 0002) : le serveur ne voit pas les flux. La détection repose sur le **client récepteur**, qui est honnête quand il appartient à la victime.
- Les visiteurs sont pour la plupart des **invités** (ADR 0006). Un abuseur peut donc multiplier les identités pour faire sanctionner quelqu'un, et derrière le CGNAT une même IP ne prouve rien.
- OmeTV bannit automatiquement après plusieurs plaintes rapprochées, et « tient compte de facteurs visant à éviter les bans injustifiés », sans dire lesquels.

Volume au maximum (calculs dans l'annexe des coûts) :
- 540 000 minutes-utilisateur par mois ;
- environ **3,78 millions d'images analysées sur les téléphones** ;
- environ **227 000 images envoyées au serveur** (5 % de cas suspects, le repli quand le modèle local manque, et les captures jointes aux signalements).

## Chaîne de détection

1. **Flou protecteur sur le client récepteur.** La vidéo distante reste floutée **tant qu'aucune image n'a été jugée sûre**. Pas de plafond de durée : le flou ne se lève jamais tout seul. Le modèle local est NSFWJS (MobileNetV2, licence MIT), chargé à la demande et mis en cache par le service worker. Il analyse une image toutes les 3 s au début de l'appel, puis toutes les 10 s.
2. **Si le modèle local ne se charge pas, ou s'il met plus de 2 s à rendre son verdict** sur un appareil lent : la première image est envoyée au serveur pour un verdict, rendu en moins d'une seconde la plupart du temps. Si le serveur ne répond pas non plus en 3 s, le flou reste et un bouton **« Afficher quand même »** apparaît. C'est le choix explicite d'un adulte, valable pour cette rencontre seulement.
3. **Image suspecte** (score local ≥ 0,3) : le flou est remis immédiatement et l'image part au serveur (`POST /moderation/echantillons`).
4. **Analyse serveur** par le service Python `analyse-media` (ADR 0012). L'image est **supprimée dès qu'elle a été analysée**. Seuls restent le score, le modèle et sa version, l'horodatage et les identifiants. **Il n'y a pas d'échantillon d'audit** : le calibrage se fait hors ligne, sur des jeux de test, jamais sur des images d'utilisateurs. Seule exception : une image au-dessus du seuil de sanction devient une **preuve** (ADR 0008).

## Tel que construit le 26/12/2026

Ces points remplacent ceux du texte d'origine, ici et dans les ADR 0008 et 0012 :

- Le client envoie une image à `POST /api/v1/rencontres/{id}/images`. Il n'y a pas de modèle sur le téléphone : le serveur juge toutes les images (une toutes les 3 s jusqu'à 3 images sûres de suite). **Ensuite, plus aucune ne part**, sauf après un signalement pour nudité ([ADR 0028](0028-verification-debut-appel-et-signalement.md)). Avant, il y en avait encore une toutes les 10 s.
- **Depuis le 27/12/2026, la note ne concerne qu'un pénis ou un vagin visible**, trouvé par NudeNet ([ADR 0012](0012-service-python-analyse-media.md)).
- Note inférieure à 0,25 : image sûre. De 0,25 à 0,6 : image douteuse ; le site la cache après deux images douteuses de suite, sans autre effet. À partir de 0,6 : signalement automatique `NUDITE` et fin de la rencontre, sans blocage ([ADR 0020](0020-se-recroiser.md)).
- Avec l'ancien modèle, Marqo, **le seuil de 0,2 avait été relevé à 0,6 le 26/12/2026**, car trop d'images normales étaient cachées. Mesure sur 4 images de webcam habillées et leurs variantes : environ 0,06 en temps normal, mais jusqu'à 0,42 sur un gros plan du cou, 0,32 dans le noir et 0,49 sur une image unie (caméra bouchée). En contrepartie, une nudité peu nette, notée entre 0,2 et 0,6, n'est plus cachée. L'effet sur la détection n'a pas été remesuré.
- **R1 demande 2 personnes fiables différentes en 24 h**, et non une seule. L'image vient du navigateur de celui qui regarde : une personne malveillante pourrait en fabriquer une fausse, et le modèle peut se tromper.
- **R1 bis** : une personne non fiable coupe l'appel et bloque, mais ne compte pas pour une suspension.
- **L'image n'est jamais gardée, même au-dessus de 0,6.** Conserver des images de nudité, peut-être de mineurs, est un risque légal. Le dossier de l'administrateur montre la note et le chat.
- Réglages : `app.images` dans `application.yml`. Le seuil des images douteuses se change avec `SEUIL_SEVERITE`, de 0,01 à 0,6. Une valeur choisie pour Marqo n'a plus le même sens : la remettre à 0,25.

## Règles de sanction (identiques partout dans le plan, les flux et l'admin)

**Rapporteur fiable** : un visiteur rattaché à un compte Google, ou invité en phase A, ou dont l'appareil a au moins 24 h et au moins 3 rencontres de plus de 30 s. Il ne doit pas être lui-même sanctionné ni marqué « rapporteur abusif ». Est marqué abusif un visiteur qui signale plus de 50 % de ses rencontres sur 24 h (au moins 6 signalements), ou dont 2 signalements ont mené à une sanction ensuite annulée.

| # | Déclencheur | Effet |
|---|---|---|
| R0 (voir [ADR 0020](0020-se-recroiser.md)) | **N'importe quel signalement**, quel qu'en soit le motif | Fin immédiate de la rencontre. Les deux personnes peuvent se recroiser. **Aucune suspension.** |
| R1 | Image venue d'un **rapporteur fiable** avec un score serveur ≥ 0,9 en « nudité explicite » | Sanction graduée sur l'ancre de la personne signalée |
| R2 | **3 signalements** de **3 rapporteurs fiables distincts** (appareils distincts, `sub` Google distincts s'il y en a) en **24 h glissantes** | Sanction graduée |
| R1 bis | Même image, mais venue d'un rapporteur non fiable | Image supprimée, seul le score est gardé. **Aucun effet** : elle ne compte pas dans R2, réservée aux rapporteurs fiables |

**Graduation**, calculée sur 90 jours glissants pour la même ancre : 1re sanction **24 h**, 2e **7 jours**, 3e et suivantes **30 jours**. **Pas de bannissement définitif automatique.** Il n'y a aucune revue humaine avant la sanction, puisqu'il n'y a pas de modérateurs. Le garde-fou est **après coup** : une contestation par sanction, traitée par Sidy sur la page d'administration. Une sanction annulée pénalise la fiabilité de ceux qui l'ont provoquée.

**Pourquoi c'est difficile à détourner** : l'appariement est aléatoire, donc un abuseur ne choisit pas qui il rencontre. Pour atteindre R2, il lui faudrait retomber sur sa cible avec 3 identités fiables différentes, chacune âgée d'au moins 24 h, en moins de 24 h. Pour R1, il lui faudrait une identité fiable et une fausse image. Ce risque reste possible : il est mesuré (taux d'annulation des sanctions) et borné par la graduation et la contestation.

**Alertes graves** : les motifs `MINEUR` (l'interlocuteur semble mineur) et `CHANTAGE` (sextorsion, menaces) appliquent R0, gèlent automatiquement les preuves et **notifient Sidy** par e-mail ou par Telegram. **Aucune suspension automatique sur le seul motif.** La suite (signalement à la police, conservation) relève de la procédure de la phase B.

## Conséquences

- Feature `moderation` : `ClassifieurImagePort`, `StockagePreuvePort`, service de domaine `PolitiqueSanction` (règles R0 à R2, graduation), `NotificationAlertePort`.
- Indicateurs : taux de sanctions annulées (au-delà de 10 %, on relève les seuils), rapporteurs abusifs, part des appareils sans modèle local.
- **Évaluation obligatoire avant la phase B** : taux de faux positifs et de faux négatifs du modèle local et du modèle serveur, sur des images non sexuelles de personnes à peau foncée en lumière faible, et sur un jeu adulte autorisé.

## Sources

- Règles OmeTV (bannissement automatique après plusieurs plaintes rapprochées, capture d'écran et messages joints) : https://ome.tv/rules/ (consulté le 25/12/2026).
- NSFWJS, licence MIT : https://github.com/infinitered/nsfwjs (officiel, consulté le 25/12/2026).
