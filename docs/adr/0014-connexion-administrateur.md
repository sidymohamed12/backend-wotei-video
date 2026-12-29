# 0014. Connexion de l'administrateur : mot de passe et code Telegram

Statut : accepté (29/12/2026, une fois en ligne). Remplace « Google et TOTP » prévu au plan pour l'administration.

## Contexte

Un seul administrateur, Sidy. Il n'y a pas de connexion Google dans l'application. Sidy a choisi Telegram pour recevoir les alertes.

## Décision

- Un mot de passe, dont seule l'empreinte BCrypt est dans la configuration, puis un code à 6 chiffres envoyé sur Telegram.
- Code valable 5 minutes, 5 essais, une seule utilisation, 5 envois par heure au plus.
- Session de 2 heures dans Redis, fermée tout de suite à la déconnexion. Cookie `HttpOnly`, `SameSite=Strict`, envoyé aux seules routes `/api/v1/admin`.
- Telegram est un service extérieur : ses messages ne contiennent ni identifiant, ni contenu du chat, seulement le type et le nombre de dossiers.
- Le code part toujours dans la discussion privée de Sidy. Les alertes peuvent aller dans un groupe séparé (`TELEGRAM_ALERTES_CHAT_ID`, ajouté le 26/12/2026) : ses membres ne voient jamais les codes.

## Conséquences

- Si Telegram est en panne, on ne peut pas se connecter. Les alertes attendent et repartent toutes seules.
- Quelqu'un qui connaît le mot de passe peut épuiser les 5 envois de l'heure. Sidy reçoit alors des codes qu'il n'a pas demandés : il doit changer le mot de passe.
- Chaque lecture de dossier et chaque décision est inscrite dans `journal_admin`.

## Autres choix écartés

- **Google et TOTP** : il faudrait ajouter Google pour une seule personne.
- **Mot de passe seul** : trop faible pour protéger des preuves.
