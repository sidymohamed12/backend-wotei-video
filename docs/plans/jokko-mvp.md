# Plan : vidéo-chat aléatoire au format OmeTV pour le Sénégal (`jokko`)

Annexes :
- `docs/plans/jokko-conformite-moderation.md` : mineurs, phases A et B, droit sénégalais ;
- `docs/plans/jokko-paliers-couts.md` : dimensionnement pour 900 utilisateurs par jour et coûts ;
- `docs/diagrams/jokko-system-design.md` : diagrammes d'architecture ;
- `docs/flows/jokko-*.md` : flux prévus (accès, mise en relation, déconnexion, signalement) ;
- [toutes les décisions et leur statut](../README.md#adr--décisions-darchitecture).

## État au 29/12/2026

Le site est en ligne sur `jokko.live`. Cette partie fait foi ; les suivantes sont la conception du 25/12/2026, gardée pour mémoire.

**Fait**
- entrée sans compte : règles, 18 ans déclarés, anti-robot, codes d'invitation, tous les pays ouverts ;
- mise en relation aléatoire, appel vocal ou vidéo relayé, chat, Suivant et Arrêter ;
- reprise après une coupure, et pendant une mise à jour du serveur ;
- flou, analyse des images, signalement, suspension, contestation ;
- administration séparée, utilisable en local : alertes, contestations, bannissements, invitations, statistiques, preuves gelées ;
- effacement de ses données, nombre de personnes en ligne, pages légales en français et en anglais ;
- déploiement automatique, WAF, [test de charge](../test-de-charge.md) ; surveillance codée, [à installer](../surveillance.md).

**Abandonné**

| Idée | À la place |
|---|---|
| « Je suis », genre déclaré | rien (Sidy, 29/12/2026) |
| Offre premium | rien (ADR 0011) |
| Application Android ou iPhone | le site, installable depuis le navigateur |
| Wolof | anglais |
| OVHcloud et Netlify | un seul serveur AWS à Paris |
| Google et TOTP pour l'administrateur | mot de passe et code Telegram (ADR 0014) |
| Choix du pays | pays déduit de l'adresse IP (ADR 0015) |
| Suspensions de 24 h, 7 j puis 30 j | durée fixe et réglable, par adresse IP (ADR 0016) |
| Analyse sur le téléphone | analyse par le serveur (ADR 0012) |
| JWT et tickets | un cookie signé (ADR 0013) |

**Reste à faire**
- passer le WAF en blocage, après lecture des journaux ([guide](../waf-et-serveur-ferme.md)) ;
- installer la surveillance ;
- décider d'un plafond de débit vidéo : le relais gratuit suffit à environ 125 visiteurs par jour ([mesure](../test-de-charge.md)) ;
- décider du [tunnel Cloudflare](../tunnel-cloudflare.md) ;
- mesurer la latence du relais depuis Dakar ;
- avant une ouverture au public : vérification d'âge, personne chargée des alertes graves, juriste et CDP ([conditions B1 à B7](jokko-conformite-moderation.md)).

Pas commencé, sans décision : connexion Google, mode économie de data.

## 1. Objectif

À la fin du MVP doit exister une **application web mobile (PWA)**, ouverte **24 h sur 24**, au format **OmeTV** :
- « Démarrer », « Suivant » et « Arrêter » ;
- choix du pays, avec seul le Sénégal actif ;
- vidéo aléatoire avec un **chat texte** à côté ;
- signalement avec capture d'écran et messages ;
- sanctions automatiques.

L'accès se fait **en invité, sans compte**, avec une **connexion Google facultative**. Il n'y a ni modérateurs ni offre premium. L'interface est en français et en wolof. Au plus **900 utilisateurs par jour**.

**Hors périmètre pour l'instant** :
- vérification d'âge, selfie, OCR (préparés dans le service Python) ;
- téléphone par SMS ;
- autres pays ;
- mode couple, traduction, profils sociaux ;
- application native, notifications push ;
- toute monétisation, définitivement.

**Interprétation à confirmer** : le message « pas connexion facultatif » est compris comme « accès invité, connexion facultative » (ADR 0006).

### 1.1 Exigences fonctionnelles

| # | Exigence | MVP | Plus tard |
|---|---|---|---|
| F1 | Accueil : règles à accepter, case « j'ai 18 ans ou plus » (déclarative), pays, Turnstile | ✔ | |
| F2 | Connexion Google facultative, à tout moment | ✔ | |
| F3 | Codes d'invitation, exigés en phase A | ✔ | |
| F4 | Démarrer / Arrêter / Suivant, appariement aléatoire par pays (ADR 0005) | ✔ | |
| F5 | Vidéo 1-à-1 relayée (IP masquée), modes standard, économie et audio seul, compteur de data | ✔ | |
| F6 | Chat texte à côté de la vidéo, filtre des liens et numéros | ✔ | |
| F7 | Reprise après une coupure réseau de moins de 10 s | ✔ | |
| F8 | Signalement en 2 gestes : capture de la vidéo reçue + messages du serveur, fin d'appel et blocage (R0) | ✔ | |
| F9 | Flou jusqu'à la première image sûre, détection sur l'appareil, analyse serveur par `analyse-media` | ✔ | |
| F10 | Sanctions automatiques R1 et R2, graduées (24 h, 7 j, 30 j), contestation | ✔ | |
| F11 | Alertes graves (`MINEUR`, `CHANTAGE`) : gel des preuves et notification à Sidy | ✔ | |
| F12 | Page d'administration réservée à Sidy : alertes, contestations, invitations, gel | ✔ | |
| F13 | Effacement de mes données (`DELETE /moi`), compteur de personnes en ligne | ✔ | |
| F14 | Pages légales et règles, en français et en wolof | ✔ | |
| F15 | Vérification d'âge (service Python ou prestataire), ancrage par téléphone | | phase B |
| F16 | Autres pays, mode couple, traduction du chat, profils sociaux, application native | | plus tard |

### 1.2 Exigences non fonctionnelles

| # | Exigence | Cible |
|---|---|---|
| NF1 | Attente avant appariement (au moins 10 personnes en file) | médiane < 3 s |
| NF2 | De l'appariement à la première image (floutée) | médiane < 2 s |
| NF3 | RTT par le relais | < 250 ms au 75e centile, sinon revoir l'ADR 0002 |
| NF4 | Terminaux | Android 8 et plus, 2 Go de RAM, bundle initial < 200 Ko compressé, modèle NSFWJS chargé à la demande |
| NF5 | Réseau | utilisable à 300 kbit/s, repli audio sous 100 kbit/s |
| NF6 | Disponibilité | 99,5 %. Un redémarrage du back-end ne coupe pas les appels en cours |
| NF7 | Sécurité | règles du skill (CSRF, rate-limit, révocation JWT, `Sec-Fetch-Mode`, Swagger coupé en production). Administration par Google (`sub` en liste blanche) + TOTP |
| NF8 | Vie privée | aucune donnée sur l'orientation ni la vie sexuelle, aucun selfie, aucun flux enregistré, image supprimée dès l'analyse, `sub` Google haché seulement, IP jamais exposée au pair |
| NF9 | Accessibilité | WCAG AA, en français et en wolof |

## 2. Décisions

| # | Décision | ADR | Statut |
|---|---|---|---|
| D1 | Monolithe Spring Boot avec 3 features (`acces`, `rencontre`, `moderation`), PWA Angular, service Python interne | 0001 | accepté |
| D2 | **Relais TURN forcé** pour tous : IP masquée, environ 26 € par mois au maximum | 0002 | accepté |
| D3 | Cloudflare TURN, coturn en repli | 0003 | accepté |
| D4 | WebSocket natif, ticket à usage unique, chat relayé par le serveur | 0004 | accepté |
| D5 | Appariement Redis Lua + garde PostgreSQL | 0005 | accepté |
| D6 | Invité + cookie d'appareil signé + Turnstile, Google facultatif, invitations en phase A | 0006 | accepté |
| D7 | Modération automatique R0, R1, R2, graduation 24 h / 7 j / 30 j, protection contre les faux rapporteurs, contestation traitée par Sidy | 0007 | accepté |
| D8 | Rétention par agrégat, aucune suppression logique, gel des preuves | 0008 | accepté |
| D9 | Un VPS OVH en France, Docker Compose, front sur Netlify | 0009 | remplacé : AWS |
| D10 | Conventions de schéma (séquentielles, expand / contract, index) | 0010 | accepté |
| D11 | Monétisation | 0011 | **abandonné** |
| D12 | Service Python `analyse-media` (NudeNet, AGPL-3.0) avec un contrat prêt pour l'âge et l'OCR | 0012 | accepté |
| D13 | **Porte de phase B** : ouverture au public bloquée tant que B1 à B7 ne sont pas remplis (annexe conformité, §2) | — | **Recommandation de l'architecte, non décidée par Sidy** |

## 3. Lots et tâches

Les tâches vont de l'intérieur vers l'extérieur. Branches selon `git-sidy`, PR vers `dev`. Ce lot couvre la **phase A**. La phase B fera l'objet d'une révision du plan.

| n° | Tâche | Agent | Dépend de | Branche | Critère de fin |
|---|---|---|---|---|---|
| 1 | Maquette au format OmeTV : accueil (règles, 18 ans, pays), écran vidéo + chat, Démarrer / Suivant / Arrêter, signalement, écran de sanction et de contestation, page d'administration | designer | — | `docs/maquette-ecran-video-chat` | Maquette et `DESIGN.md` validés par Sidy |
| 2 | Socle back-end (setup-projet, sécurité, Redis, V1 et V2, 3 compose avec le conteneur `analyse-media`, CI, `.env.example`) | backend-dev | — | `core/socle-backend` | Build et tests Testcontainers verts |
| 3 | Socle front Angular 22 PWA (service worker, i18n fr et wo, états, thème) | frontend-dev | 1 | `core/socle-frontend` | `ng build` propre, bundle < 200 Ko |
| 4 | Feature `acces` : invités, cookie d'appareil, Turnstile, invitations, Google, JWT invité, `/moi` (V3) | backend-dev | 2 | `feat/acces-invite-google` | Flux `jokko-acces-invite.md` testé, Swagger complet |
| 5 | Revue de 2 et 4 | reviewer + security-reviewer | 4 | — | Approuvé, sans constat bloquant |
| 6 | Passerelle WebSocket (ticket, `Origin`, heartbeat, une socket par visiteur, rate-limit) | backend-dev | 4 | `core/websocket-passerelle` | Tests de l'ADR 0004 verts |
| 7 | `rencontre` : appariement Lua + garde PostgreSQL (V4), signalisation, chat filtré, Suivant / Arrêter, reprise, blocages, `/rtc/ice-servers` (Cloudflare) | backend-dev | 6 | `feat/rencontre-appariement-signalisation` | Test de concurrence sur 200 visiteurs, flux de mise en relation et de déconnexion couverts |
| 8 | Front : accueil, `TransportMedia` (relais forcé), écran vidéo + chat, modes data, reprise | frontend-dev | 3, 4, 7 | `feat/front-ecran-video-chat` | Playwright sur deux navigateurs, vérifié sur un Android d'entrée de gamme |
| 9 | Service Python `analyse-media` (contrat v1, Falconsai, conventions de l'ADR 0012) | backend-dev | 2 | `feat/analyse-media-python` | Test de contrat vert, image Docker sans root, aucun port publié |
| 10 | `moderation` : échantillons, signalements, preuves, `PolitiqueSanction` (R0 à R2), contestations, alertes, administration, purges (V5) | backend-dev | 7, 9 | `feat/moderation-sanctions-auto` | Tests R0, R1, R1 bis, R2, graduation, rapporteur abusif, annulation, gel, purges rejouables |
| 11 | Front : flou et `ModerationLocaleService`, signalement, sanction et contestation, page d'administration, pages légales | frontend-dev | 8, 10 | `feat/front-moderation-admin` | Flou maintenu sans verdict, « Afficher quand même » après 3 s, Playwright |
| 12 | Revue de 6, 7, 9, 10 et 11 | reviewer + security-reviewer | 11 | — | Approuvé. Constats confirmés transmis à security-fixer |
| 13 | Documentation telle que construite (README, `docs/http`, messages WebSocket, contrat Python) | documentaliste | 12 | `docs/jokko-construit` | README et `docs/http` à jour |
| 14 | Mise en ligne de la phase A (invitations seulement), mesure du RTT et du taux de relais, bilan | Sidy + architecte | 13 | — | Bilan écrit, plan de la phase B révisé |

**Tâches de Sidy à lancer avant la phase B** (porte D13) :
- mandater un juriste ;
- faire les formalités CDP ;
- choisir une méthode de vérification d'âge ;
- désigner la personne qui traite les alertes graves ;
- évaluer les biais du modèle.

## 4. Contrats

Tous les endpoints sont sous le préfixe `/api/v1`, les erreurs suivent le format `ProblemDetail`, et tout `POST` qui produit un effet exige un en-tête `Idempotency-Key`.

### 4.1 REST

| Verbe et chemin | Requête | Réponse | Statuts |
|---|---|---|---|
| `POST /acces/visiteurs` | `{accepteReglesVersion, majeurDeclare, pays, jetonTurnstile, codeInvitation?}` | `{accessToken, expiresIn, visiteur:{id, pays}}` + cookies `appareil` et refresh | 201, 403, 422, 429 |
| `POST /acces/google` | `{idToken, nonce}` (Bearer) | `{accessToken, expiresIn}` | 200, 401, 403 |
| `GET /acces/google/nonce` | — | `{nonce}` | 200 |
| `POST /auth/refresh` | cookie + `X-XSRF-TOKEN` | `{accessToken, expiresIn}` | 200, 401, 403 |
| `POST /auth/logout` | cookie + `X-XSRF-TOKEN` | — | 204 |
| `GET /moi` | — | `{id, pays, googleLie, preferences}` | 200 |
| `PATCH /moi` | `{preferences:{modeData, autoSuivant}}` | idem | 200, 422 |
| `DELETE /acces/visiteurs/moi` | — | — | 204, 409 |
| `POST /rtc/tickets` | — | `{ticket, expireDansSecondes: 30}` | 201, 403 (sanction) |
| `GET /rtc/ice-servers` | — | `{iceServers, ttlSecondes, iceTransportPolicy: "relay"}` | 200, 429 |
| `GET /statistiques/en-ligne` | — | `{enLigne}` (public, nombre exact, personnes en recherche ou en appel) | 200 |
| `POST /moderation/echantillons` | multipart `{rencontreId, motif: SUSPECT / VERDICT, scoreLocal?, image}` | `SUSPECT` → 202. `VERDICT` → 200 `{sur}` | 202, 200, 403, 429, 503 |
| `POST /signalements` | `{rencontreId, motif: NUDITE / MINEUR / HARCELEMENT / HAINE / SPAM / CHANTAGE / AUTRE}` | `{signalementId}` | 201, 403, 404, 409, 410 |
| `POST /signalements/{id}/preuves` | multipart, ≤ 4 JPEG de 100 Ko au plus | — | 204, 413, 415 |
| `GET /sanctions/moi` | — | `[{id, debut, fin, motifPublic, contestable}]` | 200 |
| `POST /sanctions/{id}/contestations` | `{texte}` | `{contestationId}` | 201, 409 |
| `GET /admin/alertes` | `?statut` | liste (projection) | 200, 403 |
| `GET /admin/alertes/{id}` | — | détail + preuves `{urlPresignee 5 min, sha256}` | 200, 403, 404 |
| `POST /admin/alertes/{id}/traitement` | `{note}` | — | 204, 409 |
| `GET /admin/contestations`, `GET /admin/contestations/{id}` | — | liste et détail | 200 |
| `POST /admin/contestations/{id}/decisions` | `{decision: MAINTENUE / ANNULEE, note}` | — | 201, 409 |
| `POST /admin/invitations` | `{utilisationsMax, expireLe, note}` | `{code}` (affiché une seule fois) | 201 |
| `GET /admin/invitations`, `DELETE /admin/invitations/{id}` | — | liste, révocation | 200, 204 |
| `PATCH /admin/preuves/{id}` | `{gel: true / false}` | — | 204 |

### 4.2 WebSocket (`wss://api.<domaine>/ws/v1?ticket=…`)

Enveloppe de chaque message : `{ "v": 1, "type": "…", "id": "…", "rencontreId": "…|null", "data": {…} }`.

| Sens | Type | `data` |
|---|---|---|
| Client → serveur | `file.rejoindre` (Démarrer) / `file.quitter` | `{appel: VIDEO / VOCAL}`, vidéo si absent ([ADR 0022](../adr/0022-appel-vocal-et-video.md)) / `{}` |
| Dans les deux sens | `rtc.serveurs-ice` | demande `{}`, réponse `{iceServers, iceTransportPolicy}` |
| Serveur → client | `file.en-attente` | — |
| Serveur → client | `appariement.trouve` | `{role, pair:{pays}, modeMedia: RELAIS}` |
| Client ↔ client, via le serveur | `rtc.offre`, `rtc.reponse`, `rtc.ice` | `{sdp, iceRestart?}` / `{candidate}` |
| Client ↔ client, via le serveur | `chat.message` | `{texte}` (filtré, 500 caractères au plus) |
| Serveur → client | `chat.accuse` | `{id}` |
| Client → serveur | `session.connectee`, `session.echec` | `{typeCandidat, rttMs}` / `{raison}` |
| Client → serveur | `session.suivant`, `session.arreter`, `session.reprendre` | `{}` |
| Serveur → client | `session.terminee` | `{raison: SUIVANT / ARRET / PAIR_PARTI / PAIR_DECONNECTE / MODERATION / ECHEC_MEDIA / DELAI_REPRISE_DEPASSE}` |
| Serveur → client | `session.pair-instable`, `session.pair-revenu`, `session.reprise-ok` | `{delaiMax}`, `{}`, `{pairPresent}` |
| Serveur → client | `moderation.suspendu` | `{jusqua, motifPublic}`, puis fermeture 4403 |
| Serveur → client | `serveur.redemarrage` | `{reconnecterDans}` |
| Dans les deux sens | `ping` / `pong`, `erreur` | `{}` / `{code, message}` |

Codes de fermeture : 4401 (ticket invalide), 4403 (sanction en cours), 4409 (une autre session est ouverte), 4429 (trop de messages).

### 4.3 Ports `out` et événements entre features

| Port ou événement | Fourni par | Consommé par |
|---|---|---|
| `VisiteurLookupPort` (pays, appareil, ancienneté, Google lié, fiabilité) | acces | rencontre, moderation |
| `SanctionActivePort` (par ancre, cache Redis de 60 s invalidé après commit) | moderation | acces, rencontre |
| `RencontreLookupPort` (participants, appareils, état, dates, chat) | rencontre | moderation |
| `NotificationTempsReelPort` | shared/infrastructure/websocket | rencontre, moderation |
| `SignalementCree` | moderation | rencontre (R0 : fin de rencontre et blocage) |
| `SanctionPrononcee` / `SanctionLevee` | moderation | rencontre (coupure), acces (révocation des jetons) |
| `VisiteurSupprime` | acces | rencontre, moderation |

Les événements sont traités après commit, par des consommateurs idempotents (`processed_event`). L'état des sanctions est vérifié à chaque ticket et à chaque entrée en file : un événement perdu ne fait que retarder l'effet d'une sanction.

Le service interne Python est joint par `ClassifieurImagePort`, propre à `moderation`. Son contrat est décrit dans l'ADR 0012.

## 5. Données

### 5.1 Migrations Flyway (séquentielles)

| Migration | Contenu |
|---|---|
| `V1__socle_technique.sql` | `shedlock`, `idempotency_key`, `processed_event` |
| `V2__politique_pays.sql` | `politique_pays` (code ISO en PK, `actif`, langues, rétentions, contacts des autorités) + ligne `SN` active |
| `V4__visiteur.sql` | `visiteur` (fait, voir l'ADR 0013). Prévus au départ, non construits : `invitation`, `visiteur`, `appareil`, `refresh_token`, `journal_connexion` |
| `V3__rencontre.sql` | `rencontre`, `participant_rencontre` (fait) ; `blocage` viendra avec la modération |
| `V5__moderation.sql` | `signalement`, `analyse_image`, `preuve`, `sanction`, `sanction_ancre`, `contestation`, `alerte_grave`, `journal_admin` |

### 5.2 Tables (colonnes clés, index de l'ADR 0010)

- **`invitation`** : `id`, `code_hmac UNIQUE`, `utilisations_max`, `utilisations`, `expire_le`, `note`, `cree_le`. Une utilisation se consomme par un `UPDATE … WHERE utilisations < utilisations_max` atomique.
- **`visiteur`** : `id uuid`, `google_sub_hmac` (nullable, `UNIQUE … WHERE NOT NULL`), `pays FK`, `regles_version`, `majeur_declare_le`, `invitation_id FK` (index), `cree_le`, `dernier_vu` (index pour la purge), `version`.
- **`appareil`** : `id uuid`, `cookie_hmac UNIQUE`, `visiteur_id FK` (index), `cree_le`, `dernier_vu`, `rencontres_valides` (rencontres de plus de 30 s), `penalites_fiabilite`, `abusif_jusqu_au`.
- **`refresh_token`** : `id`, `visiteur_id FK` (index), `appareil_id FK`, `famille`, `hash UNIQUE`, `expire_le`, `revoque_le`.
- **`journal_connexion`** : `id`, `visiteur_id`, `ip_chiffree`, `port_source`, `horodatage`, `evenement`. Index `(visiteur_id, horodatage)` et `(horodatage)`.
- **`rencontre`** : `id uuid`, `pays`, `mode_media`, `demarree_le`, `terminee_le` (index), `raison_fin`.
- **`participant_rencontre`** : PK `(rencontre_id, visiteur_id)`, `appareil_id`, `role`, `rejoint_le`, `quitte_le`, `type_candidat`, `rtt_ms`. Contrainte **`UNIQUE (visiteur_id) WHERE quitte_le IS NULL`**, index `(visiteur_id, rejoint_le DESC)`.
- **`blocage`** : PK `(ancre_type, ancre_a, ancre_b)` avec `ancre_a < ancre_b` (blocage réciproque) ; une ligne par type d'ancre commun aux deux personnes (VISITEUR, APPAREIL, GOOGLE), `cree_le`, index `(ancre_type, ancre_b)`.
- **`signalement`** : `id`, `rencontre_id`, `auteur_visiteur_id`, `auteur_appareil_id`, `auteur_fiable`, `cible_visiteur_id`, `cible_appareil_id`, `motif`, `cree_le`. Contrainte `UNIQUE (rencontre_id, auteur_visiteur_id)`, index `(cible_appareil_id, cree_le DESC)`, `(cible_visiteur_id, cree_le DESC)` et `(cree_le)`.
- **`analyse_image`** (aucune image stockée) : `id`, `rencontre_id`, `emetteur_visiteur_id`, `cible_appareil_id`, `motif`, `score_local`, `score_serveur`, `modele`, `version_modele`, `cree_le`. Index `(cible_appareil_id, cree_le DESC)` et `(cree_le)`.
- **`preuve`** : `id`, `signalement_id FK` (nullable), `analyse_id` (nullable), `type` (IMAGE / CHAT), `cle_objet`, `sha256`, `conservation_jusqu_au`, `gel`. Index `(signalement_id)` et `(conservation_jusqu_au) WHERE gel = false`.
- **`sanction`** : `id`, `visiteur_id`, `regle` (R1 / R2), `rang` (1, 2 ou 3), `debut`, `fin`, `levee_le`, `motif_public`, `version`. **`sanction_ancre`** : `sanction_id FK`, `ancre_type` (APPAREIL / GOOGLE / VISITEUR), `ancre_valeur`, index `(ancre_type, ancre_valeur)`.
- **`contestation`** : `id`, `sanction_id UNIQUE FK`, `texte`, `statut`, `decision`, `note`, `decide_le`, `version`. Index `(cree_le) WHERE statut = 'OUVERTE'`.
- **`alerte_grave`** : `id`, `signalement_id FK` (index), `motif`, `statut`, `note`, `cree_le`, `traitee_le`, `version`. Index `(cree_le) WHERE statut = 'OUVERTE'`.
- **`journal_admin`** (ajouts seulement) : `id`, `action`, `cible_type`, `cible_id`, `horodatage`, `details jsonb`. Index `(cible_type, cible_id)`.

Entre features, les références se font par UUID sans `@ManyToOne`. Il n'y a aucune donnée existante : projet neuf. Expand / contract s'applique dès la mise en ligne de la phase A.

### 5.3 Redis

`file:{pays}`, `etat:{visiteurId}`, `presence:{visiteurId}`, `bloques:{ancre}`, `recents:{visiteurId}`, `sanction:{ancre}`, `ws-ticket:{t}`, `chat:{rencontreId}` (15 min), `auth:revoked:{jti}`, `auth:valid-after:{visiteurId}`, buckets Bucket4j.

## 6. Points d'attention

- **Concurrence et idempotence** :
  - appariement : script Lua, plus l'index partiel en base ;
  - fin de rencontre : `UPDATE … WHERE terminee_le IS NULL` ;
  - invitation : `UPDATE` conditionnel ;
  - signalement : contrainte `UNIQUE` et `Idempotency-Key` ;
  - décisions de l'administration : `@Version` ;
  - événements : `processed_event` ;
  - purges : rejouables.
- **Sécurité** :
  - rôles `VISITEUR` et `ADMIN`. L'administrateur se connecte par Google, avec son `sub` en liste blanche (`ADMIN_GOOGLE_SUBS`), plus TOTP ;
  - l'identifiant du pair n'est jamais exposé au client ;
  - le service Python n'est jamais exposé à Internet ;
  - les preuves sont chiffrées et ne s'ouvrent que par des URL présignées de 5 minutes, journalisées ;
  - les journaux ne contiennent ni IP en clair, ni chat, ni image.
- **Rate-limiting**, avec des seuils par IP larges à cause du CGNAT :
  - création d'invité : 30 par heure et par IP, 5 par jour et par appareil ;
  - tickets : 10 par minute ;
  - ICE : 10 par minute ;
  - échantillons : 20 par minute ;
  - signalements : 10 par heure ;
  - Suivant : 1 par seconde et 60 par minute ;
  - chat : 1 message par seconde.
- **Cache** : `SanctionActivePort`, `politique_pays`.
- **`.env.example`** :
  - socle du skill ;
  - `ACCES_MODE`, `APPAREIL_COOKIE_SECRET`, `GOOGLE_CLIENT_ID`, `ADMIN_GOOGLE_SUBS`, `TURNSTILE_SITE_KEY`, `TURNSTILE_SECRET` ;
  - `TURN_*` et `CLOUDFLARE_TURN_*` ;
  - `ANALYSE_MEDIA_URL`, `ANALYSE_MEDIA_TOKEN` ;
  - `S3_*`, `PREUVES_ENC_KEY`, `IP_ENC_KEY`, `RETENTION_*` ;
  - `ALERTE_CANAL`, `ALERTE_DESTINATAIRE` ;
  - `WS_ALLOWED_ORIGINS`.
- **Docker et CI** :
  - 3 compose, auxquels s'ajoute le conteneur `analyse-media` sur le réseau `interne` ;
  - la CI teste Java (Testcontainers, migrations, script Lua) et Python (pytest, ruff) ;
  - pas de Kubernetes.
- **Extension à d'autres pays** : voir le §9 de l'annexe des coûts (prévu à peu de frais, rien de construit).

## 7. Risques et questions ouvertes

| Risque | Gravité | Parade |
|---|---|---|
| **Mineurs** : sans vérification d'âge, un mineur entre en cochant une case | **Critique en phase B** | Phase A sur invitation seulement. Porte B1 à B7 avant toute ouverture au public |
| Sanctions contournées (cookies vidés) | Élevée | Turnstile, Google, rapporteur fiable après 24 h. Ancrage par téléphone en phase B |
| Faux rapporteurs | Moyenne | Fiabilité requise, 3 rapporteurs distincts, image avec score serveur élevé, pas de bannissement définitif, contestation, pénalité de fiabilité |
| Biais du modèle sur les peaux foncées | Élevée | Évaluation B3, flou maintenu sans verdict |
| Latence du relais forcé, si Cloudflare n'a pas de relais à Dakar | Moyenne | Mesure en phase A, retour au P2P ou passage à coturn |
| Personne ne regarde les alertes graves | Élevée | Notification à Sidy dès la phase A, personne désignée (B2) |
| Peu de monde en ligne | Moyenne | Compteur honnête, attente illimitée, invitations ; aucun bot |
| Coupures d'Internet ordonnées par l'État | Moyenne | État « hors ligne » propre |
| Python sans skill ni agent dédié | Faible | Conventions de l'ADR 0012 |

**Les seules questions encore utiles pour Sidy** : voir le rapport de l'architecte du 25/12/2026, reprises ici.
1. Confirmes-tu « accès invité sans compte, Google facultatif » ?
2. Acceptes-tu la porte de phase B (D13), ou assumes-tu une ouverture au public sans vérification d'âge ?
3. Les règles de sanction R0, R1 et R2 (seuils, durées, définition du rapporteur fiable) te conviennent-elles ?
4. ~~« Je suis »~~ : abandonné le 29/12/2026.
5. Relais forcé pour tous (IP masquée, environ 26 € par mois au maximum) : d'accord ?
6. Le service Python est-il codé par `backend-dev` ?
7. Alerte grave : par e-mail ou par Telegram ?
8. Nom de domaine ? (Le nom du produit est choisi : **JOKKO**.)

## 8. Prompts prêts à donner

**Déjà utilisés, ne pas les relancer.** Ils décrivent la conception d'origine.

- **1** — « Utilise l'agent designer pour concevoir la maquette mobile-first de `jokko` au format OmeTV. Écrans attendus :
  - accueil : règles, case 18 ans, choix du pays (SN), « Continuer avec Google » facultatif, code d'invitation en phase A ;
  - écran vidéo, avec un chat texte à côté sur ordinateur et dessous sur mobile, les boutons Démarrer, Suivant et Arrêter, Signaler, le mode data et un compteur ;
  - vidéo floutée tant qu'elle n'est pas jugée sûre, avec « Afficher quand même » ;
  - écrans de sanction et de contestation ;
  - page d'administration de Sidy (alertes, contestations, invitations).

  Lis `docs/plans/jokko-mvp.md` et `docs/flows/jokko-*.md`. Langues : français et wolof. Critère de fin : maquette validée par Sidy. Branche `docs/maquette-ecran-video-chat`. »
- **2** — « Utilise l'agent backend-dev pour le socle Spring Boot 4.2 (Java 21), selon `setup-projet.md`, `securite.md` et `infra.md` :
  - V1 et V2 (§5.1 du plan) ;
  - 3 compose comprenant un conteneur `analyse-media` factice sur le réseau `interne` ;
  - CI et `.env.example` (§6).

  Critère de fin : tests Testcontainers (PostgreSQL 19, Redis 8) verts. Branche `core/socle-backend`. »
- **3** — « Utilise l'agent frontend-dev pour le socle Angular 22 PWA (service worker, i18n fr et wo, états de données, thème de la maquette, sans `localStorage`). Critère de fin : `ng build` propre et bundle initial < 200 Ko. Branche `core/socle-frontend`. »
- **4** — « Utilise l'agent backend-dev pour coder en TDD la feature `acces` selon l'ADR 0006 et `docs/flows/jokko-acces-invite.md` :
  - V3, agrégat `Visiteur` ;
  - cookie d'appareil signé HMAC ;
  - vérification Turnstile ;
  - invitations avec consommation atomique ;
  - Google (vérification de l'ID token et du nonce, seul le HMAC du `sub` est gardé) ;
  - JWT invité avec refresh en cookie `HttpOnly` et révocation Redis ;
  - `/moi` et l'effacement ;
  - `VisiteurLookupPort`.

  Branche `feat/acces-invite-google`. »
- **5** — « Utilise l'agent reviewer, puis l'agent security-reviewer, pour relire `core/socle-backend` et `feat/acces-invite-google` : cookie d'appareil, Turnstile, Google, rate-limit derrière le CGNAT. »
- **6** — « Utilise l'agent backend-dev pour la passerelle WebSocket de l'ADR 0004 dans `shared/infrastructure/websocket` (ticket à usage unique, `Origin`, heartbeat, une socket par visiteur, codes 4401, 4403, 4409 et 4429, `NotificationTempsReelPort`). Branche `core/websocket-passerelle`. »
- **7** — « Utilise l'agent backend-dev pour la feature `rencontre`, selon les ADR 0002, 0004 et 0005 et les flux de mise en relation et de déconnexion :
  - V4, `apparier.lua`, garde PostgreSQL ;
  - relais `rtc.*` et `chat.*` réservé aux participants, filtre du chat, `chat:{rencontreId}` pendant 15 minutes ;
  - Suivant et Arrêter, reprise, blocages R0 ;
  - `/rtc/ice-servers` (Cloudflare, `relay`) ;
  - écoute de `SignalementCree` et de `SanctionPrononcee`.

  Critère de fin : test de concurrence sur 200 visiteurs vert. Branche `feat/rencontre-appariement-signalisation`. »
- **8** — « Utilise l'agent frontend-dev pour l'accueil (Turnstile, Google GIS facultatif), `TransportMedia` (`iceTransportPolicy: 'relay'`, *perfect negotiation*, ICE restart, profils standard, économie et audio, `getStats`), l'écran vidéo et chat de la maquette, et la reprise. Critère de fin : Playwright sur deux navigateurs, plus un essai sur un Android d'entrée de gamme. Branche `feat/front-ecran-video-chat`. »
- **9** — « Utilise l'agent backend-dev pour le service Python `analyse-media`, selon l'ADR 0012 :
  - FastAPI, ONNX Runtime, modèle `Falconsai/nsfw_image_detection` épinglé par SHA-256 ;
  - `POST /v1/images/analyses` ;
  - endpoints d'âge et d'OCR qui répondent `501` ;
  - en-tête `X-Service-Token` ;
  - aucune image écrite sur disque ;
  - Docker sans root, aucun port publié, pytest et ruff.

  Branche `feat/analyse-media-python`. »
- **10** — « Utilise l'agent backend-dev pour la feature `moderation`, selon les ADR 0007, 0008 et 0012 et `docs/flows/jokko-signalement-sanction.md` :
  - V5 ;
  - `POST /moderation/echantillons` (`SUSPECT` asynchrone, `VERDICT` synchrone en 2 s au plus, jamais de sanction si le service Python est indisponible) ;
  - signalements, preuves en S3 chiffré, copie du chat côté serveur ;
  - `PolitiqueSanction` : R0, R1, R1 bis, R2, rapporteur fiable et abusif, graduation 24 h / 7 j / 30 j sur 90 jours ;
  - contestations, alertes graves avec gel et notification ;
  - endpoints `/admin/*`, avec Google en liste blanche et TOTP ;
  - purges ShedLock.

  Branche `feat/moderation-sanctions-auto`. »
- **11** — « Utilise l'agent frontend-dev pour :
  - `ModerationLocaleService` (NSFWJS à la demande, mis en cache par le service worker, flou jusqu'à une image sûre, demande de verdict si le modèle est absent ou met plus de 2 s, « Afficher quand même » après 3 s sans verdict) ;
  - le signalement (capture et tampon de 3 images) ;
  - les écrans de sanction et de contestation ;
  - la page d'administration ;
  - les pages légales en français et en wolof.

  Branche `feat/front-moderation-admin`. »
- **12** — « Utilise l'agent reviewer, puis l'agent security-reviewer, pour relire les branches 6, 7, 9, 10 et 11. Points à vérifier en priorité : injection de messages dans une rencontre tierce, faux rapporteurs, accès aux preuves, isolation du service Python. Les constats confirmés vont à l'agent security-fixer. »
- **13** — « Utilise l'agent documentaliste pour documenter ce qui a été construit (README, `docs/http`, spécification des messages WebSocket, contrat de `analyse-media`). Branche `docs/jokko-construit`. »

## 9. Historique

| Date | Changement | Raison |
|---|---|---|
| 25/12/2026 | Création : plan, ADR 0001 à 0011, system design, flux, annexes | Demande initiale de system design |
| 25/12/2026 | **Révision complète** : format OmeTV, web d'abord, ouverture 24 h sur 24, 900 utilisateurs par jour au maximum, aucun modérateur, aucune offre premium (ADR 0011 abandonné), aucune vérification d'âge pour l'instant, accès invité avec Google facultatif, sanctions automatiques R0 à R2, service Python (nouvel ADR 0012), relais forcé, porte entre les phases A et B. Les features `compte`, `verificationage` et `sanction` sont retirées. Le flux d'inscription par OTP est remplacé par le flux d'accès invité. Corrections de relecture 1 à 6 intégrées | Choix de Sidy et relecture du coordinateur |
| 25/12/2026 | Documentation placée dans le projet `wotei-video` et renommée. Trois incohérences corrigées : R1 bis sans effet (ADR 0007), blocage par ancre (visiteur, appareil, Google), index de `sanction_ancre` (ADR 0010) | Relecture avant installation dans le projet |
| 25/12/2026 | Java 21 au lieu de Java 25. Projet Spring Boot 4.2.1 vide créé. Documentation placée dans le dépôt du back-end (`docs/`) | Choix de Sidy |
| 25/12/2026 | `rencontre` construite avant `acces`, sans accès invité : la connexion WebSocket est anonyme et le serveur donne à chacune un identifiant temporaire. Pas de ticket pour l'instant. Les serveurs de relais sont demandés par la socket, et seulement pendant une rencontre, car ils sont payants. L'appariement est retenté à chaque `ping` et non par une tâche planifiée. Restent à faire : reprise après coupure, « Je suis », copie du chat pour les signalements, blocages. `V3` et `V4` sont échangées | Choix de Sidy : commencer directement par la vidéo |
| 25/12/2026 | Accès construit avec un seul cookie signé (ADR 0013) : `GET /acces` et `POST /acces/visiteurs`. Les jetons, `/auth/*` et `/rtc/tickets` du §4.1 ne sont plus prévus | Bloc 2 demandé par Sidy, simplifié faute de compte |
| 25/12/2026 | Reprise après coupure construite : délai en mémoire au lieu d'une tâche ShedLock, `pairPresent` ajouté à `session.reprise-ok`, pas de message `serveur.redemarrage` | Bloc 1 demandé par Sidy ; une seule instance |
| 25/12/2026 | Modération, première partie : signalement, blocage, sanctions R2 et contestation (`V5__moderation.sql`). Blocage par visiteur seulement, copie du chat en base plutôt qu'en S3 | Suite du bloc 2 ; un cookie = un visiteur (ADR 0013). Durées 24 h, 7 j et 30 j reprises de l'ADR 0007, à confirmer par Sidy |
| 25/12/2026 | Administration côté serveur : alertes, contestations, purges (`V6__administration.sql`). Connexion par mot de passe et code Telegram au lieu de Google et TOTP. Pas de routes `/admin/invitations` ni `/admin/preuves` : codes dans la configuration, gel décidé au traitement | Telegram choisi par Sidy ; ADR 0014 |
| 26/12/2026 | Application renommée de wotei-video en **JOKKO**, package `sn.jokko` | Demande de Sidy |
| 29/12/2026 | État séparé en fait, abandonné et reste à faire. « Je suis » abandonné. Décisions appliquées passées au statut accepté | Demandes de Sidy, issues 53 et 57 |
