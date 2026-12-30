# System design prévu : vidéo-chat aléatoire au format OmeTV pour le Sénégal

Ce document décrit le système **à construire**. Les décisions viennent des ADR 0001 à 0012, au statut `proposé`, et le détail est dans `docs/plans/jokko-mvp.md`. Au maximum : 900 utilisateurs par jour, ouverture 24 h sur 24.

## 1. Contexte : qui parle à qui ?

Ce diagramme répond à la question : quels acteurs et quels systèmes externes interviennent, et lesquels sont hors du Sénégal ?

```mermaid
flowchart LR
    U["Visiteur adulte (invité)<br/>Android d'entrée de gamme, 3G/4G, Wi-Fi"]
    S["Sidy<br/>administration"]

    subgraph Produit["JOKKO"]
        PWA["PWA Angular 22"]
        API["Back-end Spring Boot 4.2"]
        PY["analyse-media (Python, interne)"]
    end

    TURN["Cloudflare Realtime TURN (anycast)"]
    TS["Cloudflare Turnstile"]

    U -- "HTTPS / WSS" --> PWA
    PWA -- "REST + WebSocket" --> API
    U -. "média chiffré de bout en bout, toujours relayé" .-> TURN
    U --> TS
    API --> TS
    API --> PY
    API -- "identifiants TURN éphémères" --> TURN
    S -- "administration, en local" --> API
    API -- "alerte grave (Telegram)" --> S
```

Hors du Sénégal : AWS (Stockholm), Cloudflare et Telegram. Ces transferts doivent être déclarés à la CDP avant la phase B.

## 2. Conteneurs : de quoi le système est-il fait, et où passe chaque flux ?

Ce diagramme répond à la question : quels processus tournent sur le serveur, et que voit le serveur ?

```mermaid
flowchart TB
    subgraph Client["Navigateur (PWA)"]
        UI["Démarrer / Arrêter / Suivant,<br/>vidéo + chat texte, Signaler"]
        RTC["TransportMedia (relais forcé)"]
        ML["Flou jusqu'à une image sûre"]
        WSC["Client WebSocket"]
    end

    subgraph VPS["Serveur AWS à Stockholm, Docker Compose"]
        CADDY["Caddy (TLS, WAF, site)"]
        APP["Spring Boot<br/>acces, rencontre, moderation, administration"]
        PY["analyse-media (FastAPI + ONNX)<br/>réseau interne seulement"]
        PG[("PostgreSQL 19")]
        RD[("Redis 8<br/>files, états, chat 15 min,<br/>rate-limit")]
    end
    TURN["Cloudflare TURN"]

    UI --> WSC --> CADDY --> APP
    APP --> PG
    APP --> RD
    APP --> PY
    RTC -. "SRTP" .-> TURN
    ML -- "images à juger" --> CADDY
```

Ce que le serveur **ne voit jamais** : le flux audio et vidéo. Il ne voit que des images du début de l'appel, et les captures d'un signalement pour nudité, supprimées dès l'analyse ([ADR 0028](../adr/0028-verification-debut-appel-et-signalement.md)), et les preuves jointes à un signalement. Les messages de chat passent par le serveur et ne sont gardés que 15 minutes, sauf s'ils sont joints à un signalement.

## 3. Carte des contextes : quelles features, et par quels ports et événements dialoguent-elles ?

Ce diagramme répond à la question : comment les features échangent-elles sans s'importer les unes les autres ?

```mermaid
flowchart LR
    AC["acces<br/>visiteurs, invitations, pays"]
    R["rencontre<br/>file, appariement, signalisation, chat, relais"]
    MO["moderation<br/>images, signalements, preuves,<br/>suspensions, contestations, alertes"]
    AD["administration<br/>connexion, journal"]

    AC -- "SuspensionPort, SignalablePort" --> MO
    R -- "AdresseVisiteurPort" --> AC
    R -- "SuspensionPort" --> MO
    MO -- "AdresseVisiteurPort, PremiereVisitePort" --> AC
    MO -- "RencontresPort" --> R
    AC -- "JournalAdminPort" --> AD
    MO -- "JournalAdminPort" --> AD
    AC -. "événement VisiteurEfface" .-> R
    MO -. "événements PersonneSignalee,<br/>SignalementEnregistre, SanctionPrononcee" .-> R
```

Une flèche pleine va de la feature qui appelle le port à celle qui le fournit. Les ports et les événements sont dans `shared`, qui fournit aussi `LocalisationPort`, `PaysOuvertPort` et `MessageAdminPort`. `analyse-media` est joint par `ClassifieurImagePort`, interne à `moderation`.

## 4. Déploiement : sur quoi ça tourne ?

Ce diagramme répond à la question : quelle infrastructure aujourd'hui ?

```mermaid
flowchart LR
    PH["Téléphones et PC au Sénégal<br/>Orange, Free/Yas, Expresso"]
    subgraph CF["Cloudflare"]
        T["TURN anycast"]
        TSV["Turnstile"]
    end
    subgraph AWS["AWS Stockholm : 1 serveur, 2 processeurs, 2 Go"]
        C["Caddy :443, WAF et site"]
        A["app Spring Boot"]
        P["analyse-media"]
        DB[("PostgreSQL")]
        RD[("Redis")]
    end
    PH -- "HTTPS / WSS" --> C --> A
    A --> P
    A --> DB
    A --> RD
    PH -. "média relayé" .-> T
    PH --> TSV
```

Pas de Kubernetes. L'analyse d'image peut passer sur un [second serveur](../second-serveur.md), codé mais pas encore installé : le premier la reprend alors en cas de panne. La suite (Afrique) est décrite dans le §9 de l'annexe des coûts, sans être construite.
