# Flux : déconnexion, perte réseau et reprise

Construit le 25/12/2026 (ADR 0002, 0004 et 0013). On distingue deux cas :

- **(a) le média se coupe, mais la socket tient** : la page relance seule la connexion vidéo (*ICE restart*), sans rien demander de spécial au serveur ;
- **(b) la socket se coupe** : perte réseau, passage du Wi-Fi à la 4G, application mise en arrière-plan, redémarrage du serveur. La rencontre attend 10 s le retour du visiteur (`app.rencontre.delai-reprise`).

Le média ne traverse pas l'application. **Un redémarrage du serveur ne coupe donc pas l'image** : seule la socket doit se reconnecter.

## 1. Coupure et reprise

```mermaid
sequenceDiagram
    autonumber
    participant A as Visiteur A
    participant WS as Passerelle WS
    participant R as rencontre
    participant B as Visiteur B

    WS->>R: suspendre(A), le délai de 10 s commence
    WS-->>B: session.pair-instable {delaiMax: 10}
    A->>WS: nouvelle connexion, avec le cookie du visiteur
    A->>WS: session.reprendre {rencontreId}
    R->>R: délai arrêté, si A est bien dans cette rencontre
    WS-->>B: session.pair-revenu
    WS-->>A: session.reprise-ok {pairPresent: true}
    Note over A,B: seul l'INITIATEUR relance la vidéo
    A->>WS: rtc.offre (ICE restart)
    WS-->>B: rtc.offre
```

- `pairPresent: false` : B est lui aussi absent. A attend `session.pair-revenu` avant toute relance, sinon deux offres se croisent.
- Sans retour dans le délai : la rencontre se termine et B reçoit `session.terminee {PAIR_DECONNECTE}`. A et B peuvent retomber l'un sur l'autre plus tard.
- Si A revient trop tard, il reçoit `session.terminee` et repart dans la file.
- Si A revient et envoie `file.rejoindre` au lieu de `session.reprendre`, sa rencontre suspendue se termine tout de suite.

## 2. Coupure ou départ voulu ?

Le code de fermeture de la socket décide.

| Code | Sens | Effet |
|---|---|---|
| 1006, 1011, 4500 | connexion cassée, ou muette depuis 30 s | reprise possible |
| 4000 | le navigateur abandonne une connexion muette pour en ouvrir une autre | reprise possible |
| 1000, 1001, 1005 | arrêt demandé, onglet fermé, page rechargée | fin immédiate |
| 4409 | même visiteur ouvert ailleurs | la nouvelle connexion décide |
| 4401 | la personne a effacé ses données depuis la page de confidentialité | fin immédiate, le site revient aux conditions |
| 4429 | trop de messages | fin immédiate |

Le navigateur ne voit pas toujours qu'une connexion est morte. Le client envoie donc un ping toutes les 10 s, et abandonne la connexion sans réponse sous 3 s.

## 3. Redémarrage du serveur

En s'arrêtant, le serveur envoie `serveur.redemarrage {reprisePossible}` à tout le monde, puis ferme les sockets sans toucher aux rencontres, dont l'état reste 2 min dans Redis. Chaque client réessaie toutes les 1 à 2 s pendant `reprisePossible` secondes (105 s), au lieu des 30 s d'une simple coupure, puis envoie `session.reprendre`. Le premier revenu lance le délai de 10 s de l'autre. La page affiche « JOKKO se met à jour. Votre appel continue. »

Une panne brutale n'envoie pas l'annonce : le client s'arrête alors après 30 s, comme pour une coupure du réseau.

Mesuré le 29/12/2026, avec deux navigateurs et la pile de production sur un ordinateur, relais vidéo coupé (vidéo en direct) :

| Arrêt de l'API | Avant | Après |
|---|---|---|
| 6 s | reprise en 6 s, image jamais coupée | pareil |
| environ 35 s | **appel perdu à 30 s** pour les deux personnes | non mesuré, couvert par la ligne suivante |
| 52 s | perdu | reprise en 52 s, image jamais coupée |

Pendant l'arrêt, l'analyse d'image ne répond pas : une image déjà visible le reste, une image cachée reste cachée. Les messages écrits et la recherche attendent le retour.

Les délais sont en mémoire, comme les connexions, car il n'y a qu'une instance (ADR 0004). Avec plusieurs instances, ils devraient passer dans Redis.

Si aucun des deux ne revient, plus aucune minuterie ne termine la rencontre. Une tâche la cherche donc chaque minute (`app.rencontre.delai-fermeture`) : ouverte en base, mais plus connue de Redis pour aucun des deux. Elle est fermée avec la raison `ERREUR_SERVEUR`, à l'heure du dernier signe de vie possible, soit 2 min plus tôt. Un appel en cours n'est jamais touché.
