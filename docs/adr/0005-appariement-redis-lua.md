# 0005 — Appariement : file d'attente Redis et script Lua atomique, PostgreSQL comme arbitre final

> Le choix du pays et les files par pays sont remplacés par l'[ADR 0015](0015-pays-par-adresse-ip.md) : une seule file, tous pays.
> Il y a une file par type d'appel, vocal ou vidéo ([ADR 0022](0022-appel-vocal-et-video.md)).
> L'exclusion des rencontres récentes et des personnes signalées est remplacée par l'[ADR 0020](0020-se-recroiser.md).

## Statut

proposé (25/12/2026, révisé le 25/12/2026). À VALIDER par Sidy.

## Contexte

Le format est celui d'OmeTV : « Démarrer », puis une mise en relation aléatoire. On peut choisir son **pays** (seul le Sénégal est actif au départ) et indiquer **« Je suis »**, un genre déclaré, invisible des autres et jamais vendu ni garanti comme filtre.

Exigences :
- ne **jamais** apparier un visiteur deux fois en même temps, même en cas de double clic ou de rejeu ;
- ne jamais réunir deux visiteurs qui se sont bloqués ;
- ne pas réunir tout de suite deux visiteurs qui viennent de se quitter ;
- fonctionner avec peu de monde en ligne, **24 h sur 24**, sans bots ni faux profils.

Volume au maximum : environ 36 personnes en appel au pic, soit moins d'une rencontre créée par seconde.

## Options

| Option | Avantages | Coûts |
|---|---|---|
| **A. Redis + script Lua** | Atomique et rapide, avec des TTL. Redis est de toute façon requis par le skill (rate-limit, révocation) | État éphémère : perdu si Redis redémarre, les clients se réinscrivent alors simplement |
| B. PostgreSQL avec `SELECT … FOR UPDATE SKIP LOCKED` | Une seule source de vérité | Petite table à très forte rotation, latence plus élevée |
| C. File en mémoire dans le processus | Le plus simple | Perdue à chaque redémarrage, impossible à répartir sur plusieurs instances |

À ce volume, **B tiendrait aussi**. A est retenu parce que Redis est déjà là et que les TTL simplifient le nettoyage des états.

## Décision

**A**, avec **PostgreSQL comme arbitre final** :
1. **Script `apparier.lua`**, idempotent et sans effet si `etat:{id}` ≠ `EN_ATTENTE`. Il parcourt au plus 50 candidats de `file:{pays}`, du plus ancien au plus récent. Il écarte :
   - le visiteur lui-même ;
   - les visiteurs dont une ancre (visiteur, appareil ou `sub` Google) est bloquée dans un sens ou dans l'autre (`bloques:{ancre}`) ;
   - les rencontres récentes (`recents:{id}`, 10 minutes, réduites à 2 minutes si moins de 10 personnes attendent) ;
   - tout visiteur dont une ancre est sanctionnée (`sanction:{ancre}`).

   **Préférence « Je suis »** (à valider) : parmi les candidats retenus, il prend d'abord un genre opposé s'il y en a un parmi les 50, sinon n'importe qui. Il n'y a jamais d'attente supplémentaire pour cette préférence. Il passe ensuite les deux visiteurs à `APPARIE`, avec le même `rencontreId`.
2. **Insertion PostgreSQL** : `DemarrerRencontreUseCase` insère `rencontre` et les deux `participant_rencontre`. L'index unique partiel `UNIQUE (visiteur_id) WHERE quitte_le IS NULL` interdit toute double participation. En cas de violation, `annuler_appariement.lua` remet les deux visiteurs en attente et une métrique est incrémentée.
3. **Retentative** : une tâche `@Scheduled` toutes les secondes, sous ShedLock, relance l'appariement pour les visiteurs en attente.
4. **Peu de monde en ligne** :
   - le nombre de personnes en ligne est affiché honnêtement, exact depuis le 26/12/2026 (`GET /api/v1/statistiques/en-ligne`) ;
   - le visiteur peut rester dans la file autant qu'il veut ;
   - au-delà de 15 s d'attente, il peut accepter « d'autres pays », option inactive tant que seul le Sénégal est ouvert.

   **Interdits** : bots, vidéos préenregistrées, faux profils.

## Conséquences

- Redis tourne sans cluster.
- Clés : `file:{pays}` (ZSET), `etat:{visiteurId}` (HASH avec un TTL de 2 minutes rafraîchi par le heartbeat), `bloques:{ancre}`, `recents:{visiteurId}`, `sanction:{ancre}`.
- Test de concurrence obligatoire : 200 visiteurs entrent dans la file en même temps sur 2 instances de test. Aucune double participation n'est tolérée, et on doit obtenir `floor(n/2)` rencontres.

## Sources

Atomicité des scripts : https://redis.io/docs/latest/develop/programmability/eval-intro/ (officiel, page non rouverte le 25/12/2026, principe stable). Format « Je suis » privé et sans filtre garanti : https://ome.tv/faq/ (consulté le 25/12/2026).
