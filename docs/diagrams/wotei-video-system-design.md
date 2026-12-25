# System design prévu : vidéo-chat aléatoire au format OmeTV pour le Sénégal

Ce document décrit le système **à construire**. Les décisions viennent des ADR 0001 à 0012, au statut `proposé`, et le détail est dans `docs/plans/wotei-video-mvp.md`. Au maximum : 900 utilisateurs par jour, ouverture 24 h sur 24.

## 1. Contexte : qui parle à qui ?

Ce diagramme répond à la question : quels acteurs et quels systèmes externes interviennent, et lesquels sont hors du Sénégal ?

```mermaid
flowchart LR
    U["Visiteur adulte (invité ou Google)<br/>Android d'entrée de gamme, 3G/4G, Wi-Fi"]
    S["Sidy<br/>page admin minimale"]

    subgraph Produit["wotei-video"]
        PWA["PWA Angular 22"]
        API["Back-end Spring Boot 4.2"]
        PY["analyse-media (Python, interne)"]
    end

    TURN["Cloudflare Realtime TURN (anycast)"]
    TS["Cloudflare Turnstile"]
    GO["Google Identity Services (facultatif)"]
    CDN["Netlify (front statique)"]

    U -- "HTTPS / WSS" --> PWA
    PWA -- "REST + WebSocket" --> API
    U -. "média chiffré de bout en bout, toujours relayé" .-> TURN
    CDN --> PWA
    U --> TS
    U --> GO
    API --> TS
    API --> GO
    API --> PY
    API -- "identifiants TURN éphémères" --> TURN
    S --> PWA
    API -- "alerte grave (e-mail ou Telegram)" --> S
```

Hors du Sénégal : OVH (France), Cloudflare, Google et Netlify. Ces transferts doivent être déclarés à la CDP avant la phase B.

## 2. Conteneurs : de quoi le système est-il fait, et où passe chaque flux ?

Ce diagramme répond à la question : quels processus tournent sur le VPS, et que voit le serveur ?

```mermaid
flowchart TB
    subgraph Client["Navigateur (PWA)"]
        UI["Démarrer / Arrêter / Suivant, pays, Je suis,<br/>vidéo + chat texte, Signaler"]
        RTC["TransportMedia (relais forcé)"]
        ML["ModerationLocaleService<br/>NSFWJS, flou jusqu'à image sûre"]
        WSC["Client WebSocket"]
    end

    subgraph VPS["VPS OVH France, Docker Compose"]
        CADDY["Caddy (TLS)"]
        APP["Spring Boot<br/>acces, rencontre, moderation"]
        PY["analyse-media (FastAPI + ONNX)<br/>réseau interne seulement"]
        PG[("PostgreSQL 19")]
        RD[("Redis 8<br/>files, états, tickets, chat 15 min,<br/>rate-limit, révocation")]
    end
    S3[("Stockage objet<br/>preuves chiffrées, sauvegardes")]
    TURN["Cloudflare TURN"]

    UI --> WSC --> CADDY --> APP
    APP --> PG
    APP --> RD
    APP --> PY
    APP --> S3
    RTC -. "SRTP" .-> TURN
    ML -- "images suspectes ou demande de verdict" --> CADDY
```

Ce que le serveur **ne voit jamais** : le flux audio et vidéo. Il ne voit que des images échantillonnées, supprimées dès l'analyse, et les preuves jointes à un signalement. Les messages de chat passent par le serveur et ne sont gardés que 15 minutes, sauf s'ils sont joints à un signalement.

## 3. Carte des contextes : quelles features, et par quels ports et événements dialoguent-elles ?

Ce diagramme répond à la question : comment les features échangent-elles sans s'importer les unes les autres ?

```mermaid
flowchart LR
    subgraph shared["shared"]
        P1["VisiteurLookupPort"]
        P2["SanctionActivePort"]
        P3["RencontreLookupPort"]
        P4["NotificationTempsReelPort"]
        E["events : SignalementCree, SanctionPrononcee,<br/>SanctionLevee, VisiteurSupprime"]
    end
    AC["acces<br/>invités, invitations, Google, appareil"]
    R["rencontre<br/>file, appariement, signalisation, chat, blocages, ICE"]
    MO["moderation<br/>échantillons, signalements, preuves,<br/>sanctions, contestations, alertes, admin"]

    AC -- "implémente" --> P1
    MO -- "implémente" --> P2
    R -- "implémente" --> P3
    R -- "utilise" --> P1
    R -- "utilise" --> P2
    AC -- "utilise" --> P2
    MO -- "utilise" --> P1
    MO -- "utilise" --> P3
    MO -- "utilise" --> P4
    MO -- "publie" --> E
    AC -- "publie VisiteurSupprime" --> E
    E -- "SignalementCree : fin + blocage<br/>SanctionPrononcee : coupure, sortie de file" --> R
    E -- "SanctionPrononcee : révocation des jetons" --> AC
```

`NotificationTempsReelPort` est implémenté dans `shared/infrastructure/websocket`. `analyse-media` est joint par le port `ClassifieurImagePort`, qui est interne à `moderation`.

## 4. Déploiement : sur quoi ça tourne ?

Ce diagramme répond à la question : quelle infrastructure pour la phase A, et pour la phase B jusqu'à 900 utilisateurs par jour ?

```mermaid
flowchart LR
    PH["Téléphones et PC au Sénégal<br/>Orange, Free/Yas, Expresso"]
    subgraph NET["Netlify"]
        F["PWA statique"]
    end
    subgraph CF["Cloudflare"]
        T["TURN anycast"]
        TSV["Turnstile"]
    end
    subgraph OVH1["OVH France : 1 VPS, 4 à 8 vCPU, 8 à 16 Go"]
        C["Caddy :443"]
        A["app Spring Boot"]
        P["analyse-media"]
        DB[("PostgreSQL")]
        RD[("Redis")]
    end
    subgraph OVH2["OVH, autre région"]
        B[("Object Storage")]
    end
    PH --> F
    PH -- "HTTPS / WSS" --> C --> A
    A --> P
    A --> DB
    A --> RD
    A --> B
    PH -. "média relayé" .-> T
    PH --> TSV
```

Pas de deuxième machine, pas de Kubernetes. La suite (Afrique) est décrite dans le §9 de l'annexe des coûts, sans être construite.
