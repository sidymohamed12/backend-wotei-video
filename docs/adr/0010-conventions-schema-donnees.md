# 0010 — Conventions de schéma : migrations séquentielles, expand / contract, pas de garde de version, N+1 et index

## Statut

proposé (25/12/2026, révisé le 25/12/2026). À VALIDER par Sidy.

## Contexte

Projet neuf, un seul développeur, PostgreSQL 19 et Flyway. Les règles du skill s'appliquent : `migrations-flyway.md`, `index-postgresql.md`, `jpa-n-plus-1.md` et `soft-delete.md`. La question des suppressions est traitée dans l'ADR 0008 (aucune suppression logique).

## Décisions

1. **Numérotation des migrations** : séquentielle (`V1__…`), plutôt qu'horodatée. Il n'y a qu'un développeur, donc pas de collisions réelles. La CI refuse deux migrations portant le même numéro.
2. **Changement cassant** : expand / contract en 3 livraisons (ajout, migration des données par lots, retrait), dès la première mise en ligne de la phase A.
3. **Garde de version au démarrage** : non. Une seule application lit la base, et `validate-on-migrate` suffit. Une garde empêcherait de revenir à la version N-1 de l'application.
4. **N+1** :
   - toutes les associations en `LAZY` ;
   - les références entre features se font par UUID, sans `@ManyToOne` ;
   - les seules listes sont celles de la page d'administration (contestations, alertes graves, signalements d'une cible) : elles passent par des **projections DTO** ;
   - pour le détail d'une alerte, deux requêtes (l'alerte, puis ses preuves) ;
   - un test de comptage des requêtes (via `Statistics` de Hibernate) sur la liste des alertes. `datasource-proxy` est inutile à ce volume.
5. **Index**, dérivés des requêtes prévues :

| Requête | Index |
|---|---|
| Participation active unique (garde de l'appariement) | `UNIQUE (visiteur_id) WHERE quitte_le IS NULL` sur `participant_rencontre` |
| Visiteur par `sub` Google | `UNIQUE (google_sub_hmac) WHERE google_sub_hmac IS NOT NULL` |
| Appareil par empreinte | `UNIQUE (cookie_hmac)` |
| Signalement unique par rencontre et par auteur | `UNIQUE (rencontre_id, auteur_visiteur_id)` |
| Règle R2 : signalements visant une ancre sur 24 h | `(cible_appareil_id, cree_le DESC)`, `(cible_visiteur_id, cree_le DESC)` |
| Sanction en cours d'une ancre (lue à chaque ticket, avec un cache Redis devant) | `(ancre_type, ancre_valeur)` sur `sanction_ancre`, puis jointure sur `sanction` pour lire `fin` |
| Graduation sur 90 jours | même index |
| Alertes graves ouvertes | `(cree_le) WHERE statut = 'OUVERTE'` (partiel) |
| Contestations ouvertes | `(cree_le) WHERE statut = 'OUVERTE'` (partiel) |
| Invitation par code | `UNIQUE (code_hmac)` |
| Purges | `(dernier_vu)` sur `visiteur`, `(terminee_le)` sur `rencontre`, `(horodatage)` sur `journal_connexion`, `(conservation_jusqu_au) WHERE gel = false` sur `preuve` |
| Clés étrangères | un index par clé étrangère |

Ni `pg_trgm` ni pagination *keyset* : il n'y a pas de recherche textuelle, et les volumes de l'administration restent petits.

## Conséquences

`ddl-auto: validate` partout. Tests avec Testcontainers PostgreSQL (pas de H2). Un test de migration à partir d'une base vide tourne en CI.

## Sources

Règles internes du skill `spring-boot-sidy`. Aucune dépendance externe.
