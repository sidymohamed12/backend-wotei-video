# Analyse d'image sur un second serveur

L'analyse d'image est ce qui prend le plus de processeur. Sur un second serveur, le site supporte environ **deux fois plus de visiteurs en même temps** : 130 au lieu de 55 avec des appels de 30 s, au moins 250 au lieu de 100 à 130 avec des appels de 5 min ([mesures](test-de-charge.md#vérifier-seulement-le-début-de-lappel-adr-0028)). Raisons de ces choix : [ADR 0027](adr/0027-analyse-second-serveur.md).

```mermaid
flowchart LR
  V[Visiteurs] -->|HTTPS| S1[Premier serveur : site, API, base]
  S1 -->|images, tunnel chiffré| S2[Second serveur : analyse]
  S1 -.->|si le second ou la liaison tombe| L[Analyse sur le premier serveur]
```

## Si le second serveur tombe

Rien à faire, le site continue :

| Ce qui arrive | Ce que fait l'API |
|---|---|
| Second serveur arrêté, figé, ou liaison coupée | elle analyse sur le premier serveur, y compris l'image en cours (2 s de plus au pire) |
| Pendant la panne | une seule image toutes les 30 s essaie de nouveau le second |
| Il revient | elle y retourne seule, en 30 s environ |
| Second serveur débordé, mais en marche | l'image est refusée, comme avec un seul serveur : la reprendre ralentirait tout le site |

Pendant la panne, le site ne supporte plus que ce que tient un seul serveur. La [surveillance](surveillance.md), une fois installée, prévient.

## Installer

Avant tout, le premier serveur doit avoir reçu cette version par `preprod`.

1. **Créer le second serveur** comme le premier ([guide](deploiement-gratuit.md#2-créer-le-serveur)), dans **la même région** si possible, avec la même clé. AWS impose une région au plan gratuit : si elle est différente, corriger aussi le lieu du serveur dans les mentions légales et la page de confidentialité du site. Une seule différence : ne laisser ouvert que SSH, depuis l'adresse de la personne qui installe. Ni HTTP, ni HTTPS. Si le serveur est créé par quelqu'un d'autre, « My IP » serait la sienne : choisir « Custom ».
2. **Sur le premier serveur**, Security Group > Inbound rules > Add rule : type « Custom UDP », port `51820`, source : l'adresse du second serveur suivie de `/32`.
3. Dans ce dossier, sur `preprod` à jour :

```bash
./outils/serveur-analyse.sh ubuntu@ADRESSE_DU_PREMIER ubuntu@ADRESSE_DU_SECOND ~/.ssh/jokko
```

Si le second a une autre clé SSH, l'ajouter à la fin. Le script essaie une vraie image avant de toucher au site. S'il échoue, le site reste comme il était. À la bascule, l'API redémarre : les appels en cours sont coupés un court moment.

## Revenir à un seul serveur

À faire **avant** de supprimer le second :

```bash
./outils/serveur-analyse.sh --revenir ubuntu@ADRESSE_DU_PREMIER ~/.ssh/jokko
```

Supprimer ensuite la règle UDP `51820`.

## Relancer l'installation

La même commande, sans risque, dans ces cas :

- `analyse-media/` a changé : le déploiement automatique ne met à jour que le premier serveur ;
- un serveur a changé d'adresse, ce qui arrive après « Stop » chez AWS. Corriger aussi la règle UDP.

Après un simple redémarrage, tout revient seul. Si c'est le premier serveur qui redémarre, la liaison peut mettre 1 à 2 minutes, et l'analyse se fait sur place en attendant.

## Compte AWS

- **Même compte** : les deux serveurs se partagent le crédit, qui dure donc deux fois moins longtemps (environ 2 mois et demi pour 100 $, estimation).
- **Compte d'une autre personne** : elle doit l'ouvrir elle-même, à son nom. L'offre gratuite est prévue par client : AWS peut fermer un compte ouvert pour la doubler. Le propriétaire de ce compte a accès à la machine où passent les images des visiteurs.

Si ce compte ferme, le site continue sur le premier serveur.
