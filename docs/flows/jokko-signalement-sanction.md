# Flux prévu : détection, signalement, sanction automatique, contestation et alertes graves

Les sections 2 et 3 sont **construites en partie** (ADR 0007), la section 1 est construite autrement que prévu (voir sa fin), le reste est **à construire** (ADR 0008). Il n'y a **pas de modérateurs**. Les règles R0 à R2 et leur graduation sont celles de l'ADR 0007, et nulle part ailleurs.

## 1. Détection sur le flux reçu

```mermaid
sequenceDiagram
    autonumber
    participant B as Visiteur B (récepteur)
    participant API as API /moderation/echantillons
    participant MO as moderation
    participant PY as analyse-media (Python, interne)
    participant R as rencontre
    participant A as Visiteur A (émetteur)

    B->>B: NSFWJS : 1 image toutes les 3 s, puis toutes les 10 s
    alt score local ≥ 0,3, ou modèle local absent ou lent (verdict demandé)
        B->>B: flou maintenu ou rétabli
        B->>API: POST {rencontreId, sens: RECU, motif: SUSPECT | VERDICT, image}
        API->>MO: AnalyserEchantillonUseCase (pool borné)
        MO->>MO: B participant de la rencontre, active ou finie depuis moins de 2 min ?
        MO->>PY: POST /v1/images/analyses (délai max 2 s)
        PY-->>MO: scores {nudite_explicite: 0,95}
        MO-->>B: verdict {sur: false} (réponse synchrone si VERDICT)
        alt nudite_explicite ≥ 0,9 et B est un rapporteur fiable
            MO->>MO: image conservée comme preuve (S3 chiffré, sha256)
            MO->>MO: PolitiqueSanction : R1, graduation 24 h / 7 j / 30 j
            MO-->>R: event SanctionPrononcee {ancres de A, fin}
            R->>R: fin de la rencontre (MODERATION)
            R-->>A: moderation.suspendu {jusqua}, fermeture 4403
            R-->>B: session.terminee {raison: MODERATION}
        else score élevé, mais B n'est pas fiable
            MO->>MO: image supprimée, seul le score est gardé, aucun effet (R1 bis)
        else score < 0,9
            MO->>MO: image supprimée, seul le score est gardé
        end
    end
```

Si `analyse-media` est indisponible, aucune sanction n'est prise et le flou reste côté client. Après 3 s sans verdict, le visiteur voit le bouton « Afficher quand même ».

### Tel que construit le 26/12/2026

Depuis le 29/12/2026, ce contrôle s'arrête après 3 images `SURE` de suite et recommence si A rallume sa caméra ([ADR 0028](../adr/0028-verification-debut-appel-et-signalement.md)).

```mermaid
sequenceDiagram
    autonumber
    participant B as Visiteur B (récepteur)
    participant MO as moderation
    participant PY as analyse-media
    participant R as rencontre
    participant A as Visiteur A (filmé)

    B->>B: vidéo reçue floue
    Note over B,MO: toutes les 3 s, jusqu'à 3 SURE de suite, puis plus rien
    B->>MO: POST /api/v1/rencontres/{id}/images (JPEG)
    MO->>MO: 30 images par minute au plus, B participe à la rencontre ?
    MO->>PY: POST /v1/images/analyses (2 s au plus)
    PY-->>MO: note, puis image oubliée
    alt note < 0,25
        MO-->>B: SURE : la vidéo devient nette
    else de 0,25 à 0,6
        MO-->>B: DOUTEUSE : cachée à la 2e de suite
    else au moins 0,6
        MO->>MO: signalement NUDITE avec la note (un seul par rencontre et par personne)
        MO-->>R: SignalementEnregistre : fin, sans blocage (ADR 0020)
        opt 2 personnes fiables différentes en 24 h
            MO-->>R: SanctionPrononcee
            R-->>A: moderation.suspendu
        end
        MO-->>B: NUDITE
    else service arrêté ou surchargé
        MO-->>B: 503 : la vidéo reste floue, aucun effet
    end
```

## 2. Signalement : effet immédiat R0, jamais de suspension sur le seul motif

```mermaid
sequenceDiagram
    autonumber
    participant B as Visiteur B
    participant API as API REST
    participant MO as moderation
    participant RD as Redis
    participant PG as PostgreSQL
    participant R as rencontre
    participant ADM as Sidy (notification)

    B->>B: capture de la vidéo reçue au moment du clic + 3 images en mémoire
    B->>API: POST /api/v1/signalements (Idempotency-Key) {rencontreId, motif}
    API->>MO: CreerSignalementUseCase
    MO->>MO: B participant ? rencontre terminée depuis moins de 10 min ?
    MO->>PG: INSERT signalement (UNIQUE rencontre_id, auteur_id)
    MO->>RD: copie de chat:{rencontreId} (messages relayés par le serveur, non falsifiables)
    MO-->>R: event SignalementCree
    R->>R: R0 : fin de la rencontre (sans blocage, ADR 0020)
    API-->>B: 201 {signalementId}
    B->>API: POST /signalements/{id}/preuves (≤ 4 JPEG)
    MO->>MO: preuves → analyse-media, R1 possible si B est fiable
    MO->>MO: R2 : 3 rapporteurs fiables distincts en 24 h ?
    alt motif MINEUR ou CHANTAGE
        MO->>MO: preuves gelées, alerte_grave OUVERTE
        MO-->>ADM: e-mail ou Telegram (aucune donnée sensible dans le message)
    end
```

### Tel que construit le 25/12/2026

- Pas d'en-tête `Idempotency-Key` : la contrainte unique (rencontre, auteur) suffit. Un second envoi rend le même identifiant.
- Les images ont suivi le 29/12/2026, voir plus bas. La preuve est la copie du chat par le serveur : 100 derniers messages, oubliés 15 min après le dernier. Les numéros, liens et e-mails y sont déjà masqués.
- La personne signalée voit que l'autre est parti (`PAIR_PARTI`), puis reçoit `moderation.signale`.
- Une personne suspendue reçoit `moderation.suspendu {jusqua}`, puis la connexion se ferme avec le code 4403. Elle garde l'accès à `GET /sanctions/moi` et à la contestation.
- Un signalement qui a déjà mené à une sanction ne compte pas pour la suivante.
- Une alerte `MINEUR` ou `CHANTAGE` gèle les preuves et prévient Sidy sur Telegram en une minute environ, sans aucune donnée personnelle.
- Sidy ouvre le dossier et décide : suspendre ou non, garder la preuve ou non. Une contestation annulée lève la suspension tout de suite.

### Depuis le 26/12/2026 (ADR 0016)

```mermaid
sequenceDiagram
    autonumber
    participant B as Visiteur B
    participant MO as moderation
    participant R as rencontre
    participant A as Visiteur A (signalé)
    participant T as Telegram (Sidy ou groupe de l'équipe)

    B->>MO: POST /api/v1/signalements {rencontreId, motif}
    MO->>MO: enregistre avec les empreintes IP (A et B peuvent se recroiser, ADR 0020)
    MO-->>R: SignalementEnregistre : fin de la rencontre
    MO->>MO: machines différentes en 24 h contre A, ou son adresse IP si elle lui est propre (ADR 0025) ?
    alt seuil atteint
        MO-->>R: SanctionPrononcee
        R-->>A: moderation.suspendu {jusqua}, fermeture 4403
    else seuil non atteint
        MO-->>R: PersonneSignalee
        R-->>A: moderation.signale
    end
    MO-->>T: chaque minute, les nouveaux signalements
```

### Captures d'un signalement pour nudité, depuis le 29/12/2026 (ADR 0028)

```mermaid
sequenceDiagram
    autonumber
    participant B as Visiteur B
    participant MO as moderation
    participant PY as analyse-media
    participant R as rencontre
    participant A as Visiteur A (signalé)

    Note over B: 3 images SURE : plus aucun envoi
    loop toutes les 10 s
        B->>B: une capture en mémoire, 5 au plus
    end
    B->>B: clic sur « Signaler » : dernière capture, image floue
    alt annulé
        B->>B: image comme avant, les captures reprennent
    else autre motif, « Suivant » ou fin d'appel
        B->>B: captures effacées, aucune envoyée
    else motif NUDITE
        B->>MO: POST /api/v1/signalements
        MO-->>R: SignalementEnregistre : fin de l'appel tout de suite
        MO-->>B: 201
        loop chaque capture, la plus récente d'abord
            B->>MO: POST /api/v1/rencontres/{id}/images
            MO->>MO: B a participé ? fini depuis moins de 10 min ? 30 par minute au plus
            MO->>PY: analyse (2 s au plus)
            PY-->>MO: note, puis image oubliée
            opt note d'au moins 0,6
                MO->>MO: note la plus haute ajoutée au signalement déjà fait
                opt 2 personnes fiables différentes en 24 h
                    MO-->>R: SanctionPrononcee
                    R-->>A: moderation.suspendu, fermeture 4403
                end
            end
        end
    end
```

Analyse en panne ou débordée : le signalement reste normal, compté une seule fois.

## 3. Contestation et traitement par Sidy

```mermaid
sequenceDiagram
    autonumber
    participant A as Visiteur sanctionné
    participant API as API REST
    participant MO as moderation
    participant S as Sidy (page admin)

    A->>API: GET /api/v1/sanctions/moi
    A->>API: POST /api/v1/sanctions/{id}/contestations {texte}
    API->>MO: une contestation par sanction (UNIQUE)
    S->>API: GET /api/v1/admin/contestations (projection)
    S->>API: GET /api/v1/admin/contestations/{id} (preuves floutées, URL de 5 min, accès journalisé)
    S->>API: POST /api/v1/admin/contestations/{id}/decisions {MAINTENUE | ANNULEE}
    alt ANNULEE
        MO->>MO: sanction levée, compteur de graduation corrigé
        MO->>MO: les rapporteurs à l'origine perdent en fiabilité
        MO-->>A: event SanctionLevee
    end
```

Si Sidy ne traite pas la contestation, la sanction expire d'elle-même : il n'y a pas de bannissement définitif.

## 4. Contournement des sanctions (limite connue)

```mermaid
flowchart TD
    V["Nouvelle visite"] --> G{"sub Google sanctionné ?"}
    G -- oui --> X["Refus jusqu'à la fin de la sanction"]
    G -- non --> D{"Cookie d'appareil sanctionné ?"}
    D -- oui --> X
    D -- non --> N["Accès normal"]
    N -.-> L["Limite : cookies vidés ou navigation privée<br/>= nouvel invité non sanctionné"]
```

Atténuations :
- Turnstile à la création de chaque invité ;
- rate-limit par IP, avec des seuils larges à cause du CGNAT ;
- un nouvel invité n'est jamais rapporteur fiable pendant 24 h ;
- la sanction suit aussi l'adresse IP (ADR 0016), sauf si l'adresse est celle d'un réseau partagé (ADR 0025).

En phase B, il faudra un ancrage plus fort : numéro de téléphone, ou vérification d'âge (porte de la phase B dans le plan).

## 5. Alerte grave : ce qui est préparé

En phase A, une alerte `MINEUR` ou `CHANTAGE` gèle les preuves et prévient Sidy. Sidy marque l'alerte `TRAITEE` sur la page d'administration, avec une note. Le signalement aux autorités (DSC : https://signalementcyber.dgpn.sn/, portail CAPE / IWF) suit une procédure qui reste à écrire avec un juriste. C'est une condition de la phase B.
