# 0017. Administration complète : bannissements à la main, statistiques et invitations

Statut : accepté par Sidy pour le périmètre (26/12/2026). Complète les ADR 0014 et 0016.

## Contexte

L'administrateur ne voyait que les alertes graves et les contestations. Le site public dit d'écrire pour contester une suspension, mais rien ne permettait de la lever sans contestation enregistrée.

## Décision

- **Signalements** : tous les motifs sont lisibles, avec la copie du chat. Chaque ouverture est inscrite au journal.
- **Bannir** : à partir d'un signalement, de 1 heure à 90 jours, avec une raison. Pas de bannissement définitif : une adresse IP est souvent partagée.
- **Lever** : tous les bannissements en cours de la personne s'arrêtent, et sa contestation ouverte reçoit la réponse `ANNULEE`. Un bannissement qui vise une autre personne à la même adresse IP reste.
- **Double envoi** : un bannissement identique renvoyé dans la minute est refusé (`DEJA_BANNI`).
- **Statistiques** : des nombres seulement, sur 30 jours au plus, car les signalements plus anciens sont supprimés.
- **Invitations** : un code n'est montré qu'à sa création, seule son empreinte est gardée. Il a un nombre d'utilisations et une date de fin. Une utilisation n'est comptée qu'après l'anti-robot.
- **Ouverture du site** : l'administrateur peut réserver le site aux personnes invitées. Si `ACCES_CODES_INVITATION` est rempli, le site est toujours sur invitation et ce réglage ne peut pas l'ouvrir.

## Conséquences

- Pour débannir quelqu'un qui écrit, l'administrateur le retrouve par la date de fin affichée sur son écran : le site ne montre pas encore de référence.
- Changer `VISITEUR_COOKIE_SECRET` rend tous les codes d'invitation inutilisables.
- Le module `administration` lit les tables des autres modules pour compter, sans jamais y écrire.
- L'interface est un projet Angular à part, avec son propre dépôt.
