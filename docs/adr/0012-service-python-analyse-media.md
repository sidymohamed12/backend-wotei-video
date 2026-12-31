# 0012 — Service Python interne `analyse-media` : détection de nudité dès le MVP, contrat prévu pour l'âge et l'OCR

## Statut

accepté (29/12/2026, une fois en ligne). Le modèle est NudeNet depuis le 27/12/2026 ; l'âge et l'OCR ne sont pas construits. Le service reçoit les images du début de l'appel et les captures d'un signalement pour nudité, par le même contrat ([ADR 0028](0028-verification-debut-appel-et-signalement.md)).

## Contexte

- Le serveur doit noter les images suspectes envoyées par les clients (ADR 0007), soit environ 227 000 par mois au maximum, environ 0,25 par seconde au pic.
- Plus tard, Sidy veut aussi estimer l'âge (selfie) et lire des documents (OCR), probablement en Python.
- Le service ne doit **jamais** être exposé à Internet.

## Options

| Option | Avantages | Coûts et risques |
|---|---|---|
| **A. Service Python interne** (FastAPI + ONNX Runtime, conteneur dédié) | L'écosystème des modèles et de l'évaluation des biais est en Python. Prêt pour l'âge et l'OCR. Le CPU de la signalisation reste isolé | Deuxième langage, sans skill de Sidy ni agent dédié. Un conteneur et une CI de plus |
| B. ONNX Runtime en Java, dans le monolithe | Une seule pile, aucun appel réseau | L'inférence partage la JVM de la signalisation (pool à borner). L'âge et l'OCR seront plus difficiles à intégrer. L'évaluation resterait en Python de toute façon |
| C. API tierce (Rekognition, Sightengine) | Qualité industrielle, rien à héberger | Environ 227 $ par mois chez Rekognition (barème 2021) et environ 470 $ chez Sightengine, au volume maximal. Les images partent chez un tiers, à l'étranger |

## Décision proposée

**A.**

**Contrat interne (v1)**, sur le réseau Docker `interne` seulement, sans port publié, avec un en-tête `X-Service-Token` (secret partagé) en défense en profondeur :

- `POST /v1/images/analyses` : multipart, JPEG de 100 Ko au plus. Réponse `200` `{ "modele": "…", "version": "…", "scores": { "nudite_explicite": 0.97, "suggestif": 0.40 }, "dureeMs": 180 }`. `413` si l'image est trop lourde, `415` si le type est refusé, `503` si le service est surchargé.
- `GET /health/liveness` et `GET /health/readiness` (modèle chargé).
- **Réservés pour plus tard** (déclarés `501` en v1) :
  - `POST /v1/ages/estimations` : `{ ageEstime, intervalle, vivant }` ;
  - `POST /v1/documents/lectures` : OCR d'une pièce d'identité, avec masquage des champs inutiles.

Côté Java : port `ClassifieurImagePort` avec l'adaptateur `AnalyseMediaHttpAdapter`, une couche anticorruption qui traduit les scores en `VerdictImage`. Délai maximal de 2 s, pool borné, disjoncteur. **Si le service est indisponible, aucune sanction automatique n'est prise.** Le flou reste côté client, et la rencontre n'est jamais bloquée.

**Modèle serveur** : à départager sur le jeu d'évaluation de la phase A.

| Modèle | Licence vérifiée | Commentaire |
|---|---|---|
| `Falconsai/nsfw_image_detection` (ViT) | **Apache-2.0** (fiche Hugging Face) | Usage commercial permis par la licence. **Données d'entraînement non documentées**, donc biais à mesurer. **Candidat recommandé** |
| NSFWJS (MobileNetV2), même modèle que le client | **MIT** | Cohérent avec le client, mais un second avis venant du même modèle a peu de valeur |
| NudeNet 3.4.2 (détecteur YOLOv8) | **Contradiction** : PyPI indique MIT, mais le fichier `LICENSE` de la branche `v3` est en **AGPL-3.0**. Les poids reposent sur Ultralytics YOLOv8, dont la licence est à vérifier | **À écarter** tant que la licence n'est pas clarifiée |
| OpenNSFW2 | Code MIT. **Licence des poids non indiquée** (ils dérivent du modèle Yahoo open_nsfw, aujourd'hui abandonné) | À écarter tant que ce point n'est pas éclairci |

**Conventions minimales**, puisqu'aucun skill de Sidy ne couvre Python :
- Python 3.12, `uv` ;
- FastAPI, ONNX Runtime CPU ;
- `pytest` avec un test du contrat, et un test de non-régression sur un petit jeu d'images synthétiques non sensibles ;
- `ruff` ;
- image Docker légère, utilisateur non root, `HEALTHCHECK` ;
- **aucune image écrite sur disque**, aucune image dans les journaux ;
- modèle épinglé par empreinte SHA-256.

## Tel que construit le 26/12/2026

- **Remplacé le 27/12/2026 par NudeNet, voir plus bas.**
- **Modèle retenu : `Marqo/nsfw-image-detection-384`** (Apache-2.0, 22 Mo), et non Falconsai. L'image Docker le convertit en ONNX depuis le fichier officiel, vérifié par SHA-256.
- Contrat : le corps est le JPEG lui-même, sans multipart. Une seule note, `scores.nudite`. `401` si le jeton est faux, `422` si l'image est illisible ou dépasse 1920 pixels. Les routes réservées pour l'âge et l'OCR ne sont pas déclarées.
- Un calcul à la fois sur 2 processeurs, 8 images en attente au plus, puis `503`.

Comparaison sur 15 photos habillées (dont beaucoup de peaux foncées) et 8 images de 4 tableaux de nus :

| Modèle | Note maximale, photos habillées | Nus notés au moins 0,2 | Temps relatif |
|---|---|---|---|
| Marqo | 0,06 (0,12 image assombrie) | 8 sur 8 | 1 |
| Falconsai (int8) | 0,05 | 4 sur 8 | 1,3 |
| AdamCodd (int8) | 0,11 | 7 sur 8 | 4,8 |

À 320 pixels de large, Marqo ne voit plus que 6 nus sur 8 : envoyer du **640 pixels**. Débit mesuré dans Docker sur le Mac de développement : 6 à 7 images par seconde, 116 Mo de mémoire au repos.

**Limites** : échantillon très petit, et des tableaux ne sont pas des images de webcam. Aucune image pornographique n'a été utilisée. La détection réelle reste à mesurer sur un jeu adulte autorisé.

## NudeNet remplace Marqo (27/12/2026)

À la demande du projet, seul un pénis ou un vagin visible est bloqué. Seins, fesses, torse nu, doigt d'honneur et visage jeune passent. Marqo donnait une note globale et ne pouvait pas faire cette différence.

- **Modèle : NudeNet 320n** (12 Mo), pris dans le paquet officiel `nudenet` 3.4.2 et vérifié par SHA-256. Il trouve 18 parties du corps. `scores.nudite` est la meilleure note de `FEMALE_GENITALIA_EXPOSED` ou `MALE_GENITALIA_EXPOSED`, et vaut 0 sinon.
- **Seuils : flou dès 0,25, appel coupé et signalement dès 0,6.** Les anciens (0,6 et 0,9) étaient ceux de Marqo. Un serveur déjà réglé avec `SEUIL_SEVERITE=0.6` doit passer à `0.25`, sinon plus aucune image n'est floutée avant la coupure. Au-dessus de 0,6, l'API ne démarre pas.
- Images habillées ou torse nu, au-dessus de chaque seuil :

| Images publiques | Nombre | ≥ 0,25 | ≥ 0,6 | Note maximale |
|---|---|---|---|---|
| HaGRIDv2, personnes devant une caméra | 350 | 0,6 % | 0 | 0,39 |
| Open Images, hommes torse nu | 57 | 3,5 % | 0 | 0,51 |

- **Non mesuré : la part des vrais sexes visibles qui est trouvée**, faute de dataset où l'âge des personnes est contrôlé. Un sexe petit, sombre ou coupé par le cadre peut être manqué. L'outil de mesure est prêt ([guide](../mesure-nudite.md)), il manque les images.
- **Risques acceptés par le projet** : licence AGPL-3.0, qui peut obliger à publier le code du service ; données d'entraînement du modèle non documentées, alors que le dataset NudeNet a contenu des images d'abus sur mineurs. Ce dataset reste interdit : seul le fichier du modèle est utilisé.
- Essayés puis retirés le même jour, à la demande du projet : doigt d'honneur, torse nu, visage jeune et lecture d'une pièce d'identité. **Rien ne détecte un mineur** : il reste la case « 18 ans » et le signalement.

## Conséquences

- Le service est codé par `backend-dev` avec ces conventions. À confirmer par Sidy, car aucun agent n'est dédié à Python.
- Consommation estimée : 1 vCPU et environ 1,5 Go de RAM pour un ViT-base sur CPU. Il tient sur le VPS commun (ADR 0009).
- Avant d'ajouter l'estimation d'âge en phase B : vérifier la licence du modèle retenu et sa précision sur des visages d'Afrique de l'Ouest. Le traitement est biométrique : autorisation de la CDP (loi 2008-12, art. 20).

## Sources

- Falconsai, licence Apache-2.0 : https://huggingface.co/Falconsai/nsfw_image_detection (consulté le 25/12/2026, fiche officielle du modèle).
- NudeNet : https://pypi.org/project/nudenet/ (3.4.2 du 03/07/2024, « MIT ») et https://raw.githubusercontent.com/notAI-tech/NudeNet/v3/LICENSE (AGPL-3.0), consultés le 25/12/2026, officiels mais **contradictoires**.
- OpenNSFW2 : https://github.com/bhky/opennsfw2 (code MIT, poids sans licence indiquée, consulté le 25/12/2026).
- NSFWJS (MIT) : https://github.com/infinitered/nsfwjs.
- Barème Rekognition (2021) : https://aws.amazon.com/about-aws/whats-new/2021/11/amazon-rekognition-pricing-apis. Sightengine : https://sightengine.com/pricing (officiels, à reconfirmer).
