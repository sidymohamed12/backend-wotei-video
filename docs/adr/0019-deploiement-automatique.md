# 0019. Déploiement automatique : le serveur vient chercher les versions

Statut : accepté, demandé par Sidy (26/12/2026).

## Contexte

Chaque fusion dans `preprod` doit être mise en ligne, pour l'API et pour le site. Les images publiées sont privées, et le dépôt du site aussi. Celui de l'API est public (vérifié le 29/12/2026). Le serveur n'accepte SSH que depuis l'adresse de Sidy, et ses 2 Go ne suffisent pas pour construire.

## Décision

- GitHub Actions teste, construit et publie des images privées sur `ghcr.io`, sur une machine Arm comme le serveur.
- Le serveur regarde chaque minute s'il y a une nouvelle version, puis l'installe lui-même (`outils/deploiement/mise-a-jour.sh`, lancé par systemd).
- La petite image `jokko-livraison` est publiée en dernier. Elle contient les fichiers Compose et Caddy, et désigne les images de l'API par empreinte : tout change ensemble ou rien.
- Avant l'API : copie de la base. Si la nouvelle version ne démarre pas, l'ancienne est remise.
- La livraison contient aussi les scripts du serveur : ils se remplacent seuls après une mise en ligne réussie (31/12/2026). Le second serveur lit la même livraison ([ADR 0027](0027-analyse-second-serveur.md)).
- Le serveur écrit le résultat à `/mise-en-ligne/`. GitHub Actions le lit, et devient rouge en cas d'échec.

## Conséquences

- Aucun port ouvert et aucun secret du serveur chez GitHub. Le serveur garde un jeton qui sait seulement lire les images.
- `/mise-en-ligne/` est public, mais ne montre qu'un numéro et « ok » ou « echec ».
- Qui peut fusionner dans `preprod` peut changer ce qui tourne sur le serveur.
- L'ancienne version revient, pas l'ancien schéma de la base : une migration doit rester compatible avec la version précédente.
- Une mise en ligne de l'API la redémarre. Les appels en cours continuent si elle revient en moins de 105 s : seuls le chat et la recherche s'arrêtent un moment ([mesure](../flows/jokko-deconnexion.md#3-redémarrage-du-serveur)). Celle du site ne coupe rien.

## Autres choix écartés

- **GitHub se connecte en SSH** : il faudrait ouvrir SSH à tout Internet, car les adresses de GitHub changent.
- **Machine GitHub installée sur le serveur** : elle prendrait de la mémoire et exécuterait le code des workflows à côté de la base.
