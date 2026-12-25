# 0013 — Visiteur reconnu par un seul cookie signé, sans JWT ni ticket

## Statut

proposé (25/12/2026). Précise l'ADR 0006 et remplace le ticket de l'ADR 0004. À VALIDER par Sidy.

## Contexte

L'ADR 0006 prévoyait un cookie d'appareil, un jeton de renouvellement, un jeton d'accès JWT de 10 minutes et un ticket pour le WebSocket. Il n'y a pourtant ni compte, ni mot de passe, ni application mobile : le navigateur doit seulement être reconnu d'une visite à l'autre.

## Décision

- Un cookie `visiteur` : identifiant aléatoire et signature HMAC-SHA256. Il est `HttpOnly`, `Secure`, `SameSite=Strict` et dure un an, prolongé à chaque visite.
- Le serveur vérifie la signature, puis que le visiteur existe et a accepté les règles en vigueur. Changer `app.acces.regles-version` oblige chacun à les accepter à nouveau.
- Le WebSocket utilise ce même cookie. L'origine est contrôlée à l'ouverture, ce qui empêche un autre site de l'ouvrir au nom du visiteur.
- Toute requête modifiante qui porte le cookie exige aussi le jeton CSRF (`XSRF-TOKEN` et `X-XSRF-TOKEN`), en plus du contrôle d'origine.
- À la première visite : règles acceptées, 18 ans déclarés, code d'invitation si `ACCES_CODES_INVITATION` n'est pas vide, puis Turnstile.
- Une seule connexion par visiteur. La plus récente ferme l'autre avec le code 4409.

## Conséquences

- **Le front et l'API doivent partager le même domaine**, par exemple `wotei.example` et `api.wotei.example`. Une adresse `*.netlify.app` ne marcherait pas : le navigateur n'enverrait pas le cookie.
- Révoquer un visiteur se fait en base, sans liste de jetons.
- La case « 18 ans » ne vérifie rien.
- **Un visiteur sanctionné revient en effaçant ses cookies** ou en navigation privée. Turnstile et les invitations ralentissent ce contournement, sans l'empêcher.
- L'entrée n'utilise pas `Idempotency-Key` : un visiteur connu garde son identifiant, et une première demande rejouée ne crée au pire qu'une ligne inutilisée.
- Les codes d'invitation sont partagés et réutilisables. Les codes à usage limité viendront avec l'administration.
- Google reste à faire. Il s'attachera à ce même visiteur.
- La suppression des visiteurs inactifs viendra avec les purges de la modération.
