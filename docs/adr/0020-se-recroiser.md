# 0020. Se recroiser après « Suivant » ou un signalement

Statut : accepté (26/12/2026, demandé par Sidy). Remplace, dans l'ADR 0005, l'exclusion des rencontres récentes. Remplace, dans l'ADR 0007 (R0), le blocage après un signalement.

## Contexte

Après « Suivant », deux personnes restaient séparées 2 minutes, ou 10 minutes dès que 10 personnes attendaient. Après un signalement, elles l'étaient pour toujours. À deux en ligne, chacune attendait donc devant une recherche vide.

## Décision

- **Une rencontre récente n'exclut plus personne.** On présente d'abord quelqu'un qu'on n'a pas quitté depuis 10 minutes (`delai-retrouver`). S'il n'y a que des personnes récentes, on reprend tout de suite celle quittée depuis le plus longtemps.
- **`RENCONTRE_RECROISER_MINUTES` rétablit une attente si on le veut.** Avec une valeur, deux personnes qui se sont quittées (« Suivant », « Arrêter » ou signalement) ne se recroisent pas avant ce nombre de minutes, même seules en ligne. Une coupure technique ne compte pas. Vide : tout de suite.
- **Un signalement ne sépare plus les deux personnes.** Il coupe toujours l'appel, prévient la personne signalée et compte pour le bannissement (ADR 0016).
- **La nudité détectée par l'analyse d'image ne les sépare plus non plus.** Au début de l'appel, elle l'arrête et compte pour le bannissement. Ensuite, elle confirme un signalement fait à la main ([ADR 0028](0028-verification-debut-appel-et-signalement.md)).
- La migration V11 vide la table `blocage`, que le code ne lit plus. La migration V13 l'a supprimée le 29/12/2026, une fois cette version en ligne. Les signalements sont gardés.

## Conséquences

- Une personne qui signale un harcèlement, un chantage ou un mineur, ou à qui on a montré de la nudité, peut retomber sur la même personne, surtout s'il y a peu de monde, jusqu'à son bannissement éventuel.
- Signaler plusieurs fois la même personne ne compte qu'une fois : une seule machine ne peut pas faire bannir quelqu'un.
