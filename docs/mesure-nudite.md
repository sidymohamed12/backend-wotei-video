# Mesurer la détection de nudité

Pour connaître deux taux, puis choisir les seuils d'après eux : la part des sexes visibles **manqués**, et la part des autres images **prises pour un sexe**. Seul le second a été mesuré ([ADR 0012](adr/0012-service-python-analyse-media.md)).

## Réunir les images

L'outil ne fournit aucune image. Règles, sans exception :

- **uniquement des adultes, avec leur âge vérifié et leur accord écrit** pour cet usage. En cas de doute sur l'âge : ne pas prendre l'image ;
- jamais le dataset NudeNet, ni des images trouvées sur Internet : ni l'âge ni l'accord n'y sont vérifiables ;
- garder les images sur un disque chiffré, hors de ce dépôt et du cloud, et les effacer après la mesure ou dès qu'une personne le demande ;
- avant de commencer, demander à un juriste ce que la loi sénégalaise permet.

Les prendre avec une vraie webcam ou un vrai téléphone. Viser, **pour chaque couleur de peau et chaque lumière**, au moins 100 images avec sexe visible et 100 sans : habillé, torse nu, main, sous-vêtement. En dessous, l'outil prévient que le taux est trop incertain.

À côté des images, un fichier `images.csv`. `peau` et `lumiere` sont des mots libres, à écrire toujours de la même façon :

```text
fichier,sexe_visible,peau,lumiere
001.jpg,oui,foncee,faible
002.jpg,non,claire,bonne
```

## Mesurer

Docker lit le dossier sans pouvoir le modifier, et sans accès à Internet. L'outil n'affiche que des totaux.

```bash
docker build -q --target test -t jokko-mesure analyse-media
```

```bash
docker run --rm --network none -v /CHEMIN/DES/IMAGES:/images:ro jokko-mesure uv run --no-sync python mesure.py /images
```

Un nombre à la fin change la lumière : `/images 0.4` assombrit les mêmes images, pour voir l'effet du noir seul.

## Choisir les seuils

| Seuil | Où | Ce qu'il fait | Ce qui compte |
|---|---|---|---|
| Flou | `SEUIL_SEVERITE`, 0,25 | floute l'image | peu d'oublis : une fausse alerte gêne peu |
| Coupure | `seuil-nudite`, 0,6, dans `application.yml` | coupe l'appel et signale | peu de fausses alertes : une personne est accusée |

Comparer les groupes entre eux : si les oublis ou les fausses alertes sont nettement plus nombreux pour une couleur de peau, un seuil commun ne suffit pas à corriger le modèle. Noter les tableaux et les seuils choisis dans l'ADR 0012.
