# 0015. Pays déduit de l'adresse IP, tous les pays ouverts

Statut : accepté (29/12/2026, une fois en ligne). Depuis l'[ADR 0016](0016-bannissement-par-adresse-ip.md), une empreinte de l'adresse est enregistrée. Remplace, dans l'ADR 0005, le choix du pays et les files par pays.

## Contexte

Le visiteur choisissait son pays dans une liste où seul le Sénégal était ouvert. Sidy veut un pays trouvé automatiquement, affiché aux deux personnes, et un site ouvert partout.

## Décision

- Le serveur déduit le pays de l'adresse IP, à l'entrée puis à chaque connexion WebSocket. Un pays envoyé par le navigateur est ignoré.
- La recherche se fait dans une base gardée en mémoire. **L'adresse n'est envoyée à aucun service et n'est pas enregistrée**, seul le pays l'est.
- Base : `user-country` de [ip-location-db](https://github.com/sapics/ip-location-db), licence PDDL (libre, sans mention obligatoire). Elle est téléchargée en construisant l'image Docker, au plus une fois par mois avec `outils/serveur-gratuit.sh`.
- Pays introuvable : code `ZZ`, « pays inconnu ». La personne entre quand même.
- Une seule file d'attente : chacun peut rencontrer n'importe qui. Chaque personne reçoit le pays de l'autre et le sien.
- Tous les pays sont actifs dans `politique_pays`. En fermer un : `UPDATE politique_pays SET actif = FALSE WHERE code = '..'`. Son effet est immédiat à l'entrée et à la recherche suivantes.
- La durée de conservation d'une rencontre suit le pays de la personne qui l'a déclenchée.

## Conséquences

- Le pays est celui de la connexion : un VPN ou un opérateur étranger peut donner un pays faux. Il ne prouve ni la nationalité ni le lieu de résidence.
- La base annonce 97,5 % de concordance avec GeoLite2 en IPv4. La justesse pour les opérateurs sénégalais n'a pas été mesurée.
- L'image Docker grossit de 27 Mo, et sa construction échoue si la base est introuvable.
- **[JURISTE]** Le site devient accessible à des pays dont les règles diffèrent (Europe, États-Unis) : âge minimal, protection des données, durées de conservation. Les 180 et 365 jours du Sénégal sont repris partout, à confirmer.

## Autres choix écartés

- **Position GPS du navigateur** : demande une autorisation, souvent refusée, et donne une position bien trop précise.
- **Service en ligne de localisation** : il recevrait l'adresse IP de chaque visiteur.
- **En-tête de pays de Cloudflare** : le site ne passe pas par Cloudflare.
- **DB-IP Lite** : bonne base, mais sa licence oblige à afficher un lien.
