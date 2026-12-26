# 0018. Administration utilisable depuis un seul port local

Statut : accepté, demandé par Sidy (26/12/2026). Complète les ADR 0014 et 0017.

## Contexte

L'interface d'administration ne doit pas être mise en ligne. Sidy l'ouvre sur son ordinateur seulement.

## Décision

- Toutes les routes `/api/v1/admin` exigent l'en-tête `Origin: http://localhost:7943`, même pour lire. Sans cet en-tête ou avec une autre origine : 403 `ORIGINE_REFUSEE`.
- Le port se change avec `ADMIN_PORT`. Il n'y a qu'un seul port.
- Le port n'a accès qu'à l'administration : il n'est pas ajouté aux origines du site public, qui n'ont plus accès à l'administration.
- Pour utiliser le serveur en ligne, le serveur de développement d'Angular relaie `/api` depuis le port 7943. Le navigateur ne voit que `localhost`, donc les cookies `SameSite=Strict` marchent.

## Conséquences

- Aucune page ouverte dans un navigateur, même sur le site public, ne peut appeler l'administration, sauf celle du port 7943.
- L'en-tête `Origin` est posé par le navigateur, mais un programme peut l'imiter. Le mot de passe, le code Telegram et la limite d'essais restent donc la vraie protection.
- Swagger et la page `admin.html` d'essai ne peuvent plus appeler l'administration. Cette page est supprimée.

## Autre choix écarté

- **Fermer `/api/v1/admin` sur Internet et passer par un tunnel SSH** : plus strict, mais il faudrait ouvrir le tunnel avant chaque usage.
