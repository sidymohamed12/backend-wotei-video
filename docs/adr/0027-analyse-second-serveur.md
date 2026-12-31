# 0027. Analyse d'image sur un second serveur, avec reprise sur le premier

Statut : accepté (29/12/2026, second serveur et reprise en cas de panne demandés par Sidy). Codé et essayé en local, à installer.

## Contexte

Le premier serveur s'essouffle vers 70 visiteurs en même temps, et l'analyse des images prend une grande part de son processeur. Un second serveur gratuit peut s'en charger. Mais il peut tomber, ou fermer avec son compte : le site ne doit pas en dépendre.

## Options

| Option | Limite |
|---|---|
| **Second serveur, premier en secours** | un serveur de plus à tenir à jour |
| Second serveur seul | s'il tombe, plus aucune image n'est analysée |
| Répartir les images entre les deux | le premier garde une partie du travail qu'on veut lui enlever |
| Un serveur plus gros | payant |

## Décision

- L'analyse du premier serveur **reste toujours allumée**. Au repos, elle prend environ 100 Mo de mémoire.
- L'API envoie les images au second. Si la connexion échoue ou si la réponse tarde, elle analyse l'image sur place et ne réessaie le second que toutes les 30 s, avec une seule image.
- Un second serveur **débordé** (réponse 503) n'est pas une panne : reprendre le trop-plein sur le premier ralentirait les appels de tout le monde.
- **Tunnel WireGuard** entre les deux serveurs. C'est le second qui appelle : il n'ouvre aucun port. Chaque clé privée est créée sur son serveur et n'en sort pas. Les deux serveurs peuvent être dans deux comptes AWS différents.
- **Le second ne peut rien demander au premier**, seulement répondre. Son conteneur d'analyse ne peut pas joindre Internet : une image ne peut pas en sortir par là.
- L'analyse y calcule avec 2 fils au lieu d'un : 60 images par seconde contre 36 sur le banc d'essai. Ce serveur n'a rien d'autre à faire.

## Conséquences

- `ANALYSE_MEDIA_URL` choisit le service principal, `ANALYSE_MEDIA_URL_SECOURS` celui qui le remplace. À la même adresse, il n'y a pas de secours.
- Pendant une panne, la capacité redescend à celle d'un seul serveur.
- Le port UDP 51820 du premier serveur est ouvert, pour la seule adresse du second.
- Le second se met à jour seul depuis le 31/12/2026 : il va chercher la même livraison que le premier, sans port ouvert. Il garde pour cela le même jeton, qui sait seulement lire les images du compte. Écarté : l'envoi par le premier serveur, qui demanderait d'ouvrir SSH dans le tunnel.
- **Celui qui possède le second serveur peut donc lire ce jeton**, et avec lui toutes les images privées. À revoir avant de passer au compte d'une autre personne.
- Qui possède le compte du second serveur peut techniquement voir passer les images.
