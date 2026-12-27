# Flux prévu : Démarrer, appariement, signalisation WebRTC, chat texte et « Suivant »

Ce flux est **à construire** (ADR 0002, 0004 et 0005). Les messages sont décrits dans le §4.2 du plan.

## 1. Démarrer : entrée en file et appariement

```mermaid
sequenceDiagram
    autonumber
    participant A as Visiteur A (PWA)
    participant API as API REST
    participant WS as Passerelle WS (shared)
    participant R as rencontre
    participant RD as Redis
    participant PG as PostgreSQL
    participant B as Visiteur B

    A->>API: POST /api/v1/rtc/tickets (Bearer visiteur)
    API->>API: SanctionActivePort (ancres du visiteur)
    API->>RD: SET ws-ticket:{t} A EX 30
    API-->>A: 201 {ticket}
    A->>WS: wss://…/ws/v1?ticket=t (Origin vérifiée)
    WS->>RD: GETDEL ws-ticket:{t}
    A->>API: GET /api/v1/rtc/ice-servers
    API-->>A: 200 {iceServers relais Cloudflare, ttl}
    A->>WS: file.rejoindre {appel: VIDEO ou VOCAL}
    WS->>R: RejoindreFileUseCase(A)
    R->>RD: EVAL apparier.lua (A, file du type d'appel, K=50, rencontreId)
    alt candidat B compatible (non bloqué, non sanctionné ; de préférence quelqu'un qu'on ne vient pas de quitter)
        RD-->>R: B (préférence "Je suis" opposée si disponible)
        R->>PG: INSERT rencontre + 2 participant_rencontre
        Note over PG: UNIQUE (visiteur_id) WHERE quitte_le IS NULL
        WS-->>A: appariement.trouve {rencontreId, role: INITIATEUR, pays, pair:{pays}, modeMedia: RELAIS}
        WS-->>B: appariement.trouve {rencontreId, role: REPONDANT, …}
    else personne
        RD-->>R: EN_ATTENTE
        WS-->>A: file.en-attente
    end
```

Le pair est identifié par son **pays seulement**, déduit de son adresse IP ([ADR 0015](../adr/0015-pays-par-adresse-ip.md)). `pays` est celui du destinataire du message. Ni le genre déclaré ni l'identifiant du pair ne sont envoyés au client.

## 2. Négociation WebRTC, relais forcé et flou protecteur

```mermaid
sequenceDiagram
    autonumber
    participant A as Visiteur A
    participant WS as Passerelle WS
    participant B as Visiteur B
    participant T as Cloudflare TURN

    A->>A: getUserMedia, RTCPeerConnection(iceTransportPolicy relay)
    A->>WS: rtc.offre {sdp}
    WS-->>B: rtc.offre (si A est participant actif)
    B->>WS: rtc.reponse {sdp}
    WS-->>A: rtc.reponse
    A->>WS: rtc.ice
    WS-->>B: rtc.ice
    B->>WS: rtc.ice
    WS-->>A: rtc.ice
    A-->>T: SRTP chiffré de bout en bout
    T-->>B: SRTP chiffré de bout en bout
    B->>B: vidéo de A floutée tant qu'aucune image n'est jugée sûre
    alt modèle local prêt (verdict en moins de 2 s)
        B->>B: image sûre, flou levé
    else modèle absent ou lent
        B->>WS: verdict serveur demandé (voir le flux signalement, §1)
    end
    A->>WS: session.connectee {typeCandidat: relay, rttMs}
```

Cas d'erreur : si ICE n'aboutit pas en 10 s, le client envoie `session.echec`. Le serveur termine alors la rencontre (`ECHEC_MEDIA`) et réinscrit les deux visiteurs, sans les placer dans `recents`.

## 2 bis. Passer d'un appel vocal à un appel vidéo

Ces messages vont d'un navigateur à l'autre par le canal de données WebRTC, sans passer par l'API ([ADR 0022](../adr/0022-appel-vocal-et-video.md)).

```mermaid
sequenceDiagram
    autonumber
    participant A as Visiteur A
    participant B as Visiteur B

    Note over A,B: appel vocal, micros seuls, emplacement vidéo réservé et vide
    A->>B: {passage: proposer}
    alt B accepte
        B->>B: ouvre sa caméra
        B->>A: {passage: accepter}
        A->>A: ouvre sa caméra
        Note over A,B: images floues jusqu'au premier verdict, comme en vidéo
    else B refuse, ou sa caméra ne s'ouvre pas
        B->>A: {passage: refuser}
    else A change d'avis
        A->>B: {passage: annuler}
    end
```

## 3. Chat texte pendant l'appel

```mermaid
sequenceDiagram
    autonumber
    participant A as Visiteur A
    participant WS as Passerelle WS
    participant RD as Redis
    participant B as Visiteur B

    A->>WS: chat.message {texte} (≤ 500 caractères, 1 par seconde)
    WS->>WS: A participant actif ? filtre liens, téléphones, e-mails → [masqué]
    WS->>RD: RPUSH chat:{rencontreId} (50 derniers, TTL 15 min)
    WS-->>B: chat.message {texte filtré, horodatage}
    WS-->>A: chat.accuse {id}
```

## 4. « Suivant » et « Arrêter »

```mermaid
sequenceDiagram
    autonumber
    participant A as Visiteur A
    participant WS as Passerelle WS
    participant R as rencontre
    participant PG as PostgreSQL
    participant RD as Redis
    participant B as Visiteur B

    A->>A: fermeture immédiate de RTCPeerConnection
    A->>WS: session.suivant (ou session.arreter)
    WS->>R: TerminerRencontreUseCase(A, SUIVANT)
    R->>PG: UPDATE rencontre SET terminee_le = now() WHERE id = ? AND terminee_le IS NULL
    alt 1 ligne
        R->>RD: A et B → LIBRE, recents réciproques
        WS-->>B: session.terminee {raison: PAIR_PARTI}
    else 0 ligne (double clic ou course)
        R-->>WS: rien à faire, idempotent
    end
    WS-->>A: session.terminee {raison: SUIVANT}
    Note over A: "Suivant" → file.rejoindre automatique<br/>"Arrêter" → reste hors de la file
```

Limites : 1 « Suivant » par seconde et 60 par minute. Au-delà de 30 « Suivant » à moins de 5 s de rencontre, le visiteur est signalé comme « chasseur » dans les métriques. Cela n'entraîne aucune sanction automatique.
