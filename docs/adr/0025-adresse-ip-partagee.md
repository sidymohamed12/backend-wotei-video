# 0025. Une adresse IP partagée n'est pas bannie

Statut : accepté (29/12/2026). Complète l'ADR 0016.

## Contexte

Le bannissement suit le cookie et l'adresse IP (ADR 0016). Or les opérateurs mobiles, les écoles et les cybercafés font passer beaucoup de personnes par une seule adresse IPv4. Un abonné banni bloquait alors tous ceux de la même adresse, et les signalements reçus par des personnes différentes s'additionnaient.

En IPv6, le problème ne se pose presque pas : l'empreinte porte sur la première moitié de l'adresse, propre à une box ou à un téléphone.

## Décision

- **Une adresse est dite partagée** quand au moins `ADRESSE_PARTAGEE_VISITEURS` visiteurs (3 par défaut) y ont rencontré quelqu'un en 24 h.
- **Sur une adresse partagée, le bannissement et le compte des signalements ne suivent que le cookie.** La personne signalée est bannie, ses voisins ne le sont pas et leurs signalements ne s'ajoutent pas aux siens.
- La question est posée à chaque fois, avant de bannir comme à la connexion : une adresse qui se révèle partagée après coup libère les voisins aussitôt.
- Seuls comptent les visiteurs qui ont eu une rencontre. Une personne bannie ne peut plus en avoir : vider ses cookies en boucle ne rend donc pas son adresse « partagée ».
- Les machines qui signalent sont toujours comptées par adresse. Plusieurs signalements venus d'un même réseau comptent pour un seul.

## Réglages gardés

- `SIGNALEMENTS_AVANT_BANNISSEMENT=3` et `BANNISSEMENT_HEURES=24` ne changent pas : le défaut venait de l'adresse, pas du seuil.
- Les limites de débit par adresse sont vérifiées par le test de charge (`docs/test-de-charge.md`).

## Limites acceptées

- **Sur un réseau partagé, vider ses cookies suffit pour revenir.** C'est le prix pour ne pas bloquer des innocents. L'anti-robot, l'analyse d'image et de nouveaux signalements s'appliquent encore.
- Tant que moins de 3 personnes ont utilisé une adresse dans la journée, rien ne la distingue de celle d'un foyer : une ou deux personnes peuvent encore être bloquées avec celle qui est bannie. La contestation reste ouverte.
- Quelqu'un qui prépare d'avance trois cookies, chacun avec une vraie rencontre, échappe au bannissement par adresse.

## Marqueur plus sûr, écarté pour l'instant

- **Compte vérifié par téléphone** (condition B6 du plan de conformité) : le plus solide, mais il coûte un SMS par personne et met fin à l'usage sans inscription. À rouvrir si les retours de personnes bannies deviennent fréquents.
- **Empreinte du navigateur** : peu fiable sur les téléphones, tous semblables, et contraire à ce que promet la page de confidentialité.
