# 0022. Appel vocal ou vidéo

Statut : accepté (29/12/2026, une fois en ligne). **En pause** : Sidy garde le code sans proposer l'appel vocal (31/12/2026).

## Contexte

Toutes les rencontres étaient en vidéo. On veut pouvoir parler sans se montrer, puis passer en vidéo pendant l'appel.

## Décision

- **On choisit avant la recherche.** `file.rejoindre` porte `appel` : `VOCAL` ou `VIDEO`. Absent, c'est la vidéo : les pages déjà ouvertes continuent de marcher.
- **Une file par type d'appel** (`jokko:file` et `jokko:file:vocal`). Une personne en vocal ne tombe jamais sur une personne en vidéo.
- **Le passage en vidéo demande l'accord des deux.** L'un propose, l'autre accepte ou refuse. Aucune caméra ne s'ouvre avant l'accord.
- **Ces messages ne passent pas par l'API.** Ils utilisent le canal de données WebRTC, comme l'état du micro et de la caméra. Chaque navigateur n'envoie que sa propre caméra : l'API n'a rien à autoriser.
- **Un emplacement vidéo vide est réservé dès l'appel vocal.** Passer en vidéo ne renégocie rien et ne coupe pas le son.
- **« Suivant » revient au vocal** : l'accord ne vaut que pour la rencontre en cours.

## En pause (31/12/2026)

- Le site ne propose que la vidéo tant que la variable `NG_APP_APPEL_VOCAL` ne vaut pas `true`. Le code reste dans l'API et sur le site, car il peut servir plus tard.
- Pour l'activer : essayer d'abord un appel vocal puis le passage en vidéo entre deux vrais téléphones, mettre `true` dans la variable GitHub du site, et relancer une mise en ligne.

## Conséquences

- Avec peu de monde en ligne, deux files font attendre plus longtemps qu'une seule.
- Le nombre de personnes en ligne reste global.
- L'image est vérifiée dès le passage en vidéo, comme dans un appel vidéo. Le son n'est pas analysé : en vocal, seul le signalement protège.
- Le type d'appel n'est pas enregistré en base.
- L'API doit être mise en ligne avant le site. Dans l'autre ordre, un appel vocal serait mis avec des appels vidéo.
