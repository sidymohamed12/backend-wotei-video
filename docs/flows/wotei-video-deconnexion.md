# Flux prévu : déconnexion, perte réseau et reprise

Ce flux est **à construire** (ADR 0002 et 0004). On distingue deux cas :

- **(a) le média se coupe, mais la socket tient**, par exemple lors d'un passage du Wi-Fi à la 4G ;
- **(b) la socket se coupe** : perte réseau, application passée en arrière-plan sur Android, redémarrage du serveur.

Le média passe par le relais TURN et ne transite pas par l'application. **Un redémarrage du back-end ne coupe donc pas un appel en cours** : seule la socket doit se reconnecter.

## 1. Perte réseau et reprise réussie

```mermaid
sequenceDiagram
    autonumber
    participant A as Visiteur A
    participant WS as Passerelle WS
    participant R as rencontre
    participant RD as Redis
    participant B as Visiteur B

    A->>A: iceConnectionState disconnected, puis restartIce() après 2 s
    alt socket ouverte (cas a)
        A->>WS: rtc.offre {iceRestart: true}
        WS-->>B: rtc.offre
        B->>WS: rtc.reponse
        WS-->>A: rtc.reponse
    else socket coupée (cas b)
        WS->>WS: aucun pong depuis 30 s
        WS->>R: SuspendreParticipationUseCase(A)
        R->>RD: etat:{A} = EN_REPRISE, TTL 10 s
        WS-->>B: session.pair-instable {delaiMax: 10}
        A->>A: attente 0,5 s, puis 1 s, puis 2 s
        A->>WS: nouveau ticket, puis session.reprendre {rencontreId}
        R->>RD: etat:{A} = APPARIE si même rencontreId
        WS-->>A: session.reprise-ok
        WS-->>B: session.pair-revenu
        A->>WS: rtc.offre {iceRestart: true}
    end
```

## 2. Délai de reprise dépassé

```mermaid
sequenceDiagram
    autonumber
    participant J as Tâche ShedLock (1 s)
    participant R as rencontre
    participant PG as PostgreSQL
    participant WS as Passerelle WS
    participant B as Visiteur B

    J->>R: reprises expirées → TerminerRencontreUseCase(A, PERTE_RESEAU)
    R->>PG: UPDATE … WHERE terminee_le IS NULL (idempotent)
    WS-->>B: session.terminee {raison: PAIR_DECONNECTE}
    B->>B: retour automatique dans la file, sans ajouter A aux récents
```

## 3. Fermeture de l'onglet et déploiement

- **Onglet fermé.** Sur `pagehide`, le client tente d'envoyer `session.arreter` par la socket. S'il n'y parvient pas, le flux 2 s'applique, au bout de 30 s puis de 10 s. On n'utilise pas `sendBeacon` : il ne transmet pas le jeton Bearer et rendrait l'endpoint vulnérable au CSRF.
- **Déploiement.** Avant de s'arrêter proprement, le serveur envoie `serveur.redemarrage {reconnecterDans}`, avec un délai aléatoire de 1 à 5 s pour étaler les reconnexions. Pendant le déploiement, la durée de reprise passe de 10 à 20 s. Les appels continuent par le relais, et les clients renvoient `session.reprendre`.
