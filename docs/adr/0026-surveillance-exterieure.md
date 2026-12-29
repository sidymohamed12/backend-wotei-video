# 0026. Surveillance depuis l'extérieur

Statut : accepté (29/12/2026, Telegram et liste d'e-mails demandés par Sidy). Codée et essayée en local, à installer.

## Contexte

Rien ne prévenait quand le site tombait. Un serveur en panne ne peut pas l'annoncer lui-même : le contrôle doit tourner ailleurs, et prévenir en moins de 5 minutes.

## Options

| Option | Coût | Limite |
|---|---|---|
| **Worker Cloudflare, chaque minute** | 0 $ | un peu de code à garder |
| Service tout fait (UptimeRobot, Better Stack) | 0 $ | contrôle toutes les 3 à 5 min en gratuit, un compte de plus, rien sur le disque ni la mémoire |
| GitHub Actions planifié | 0 $ | toutes les 5 min au mieux, souvent en retard |

## Décision

- Un Worker (`surveillance/`) contrôle chaque minute le site, l'API et l'état du serveur. Cloudflare sert déjà à l'anti-robot et au relais vidéo : aucun compte de plus.
- **Alerte au troisième échec de suite**, puis un message au retour. Une mise en ligne ne réveille personne.
- Les messages partent sur Telegram et par e-mail. L'un marche même si l'autre est en panne. Un message que personne n'a reçu est renvoyé à la minute suivante.
- La liste des adresses est dans `.env.serveur` (`ALERTES_EMAILS`), envoyée à Cloudflare comme secret par `outils/installer-surveillance.sh`.
- **Le serveur écrit son état dans un fichier, il n'envoie rien.** Il n'y a donc qu'un seul endroit qui prévient, et le mot de passe de la boîte d'envoi n'est pas sur le serveur. Si le serveur se tait, c'est aussi une alerte.
- L'e-mail part en TLS par une boîte existante (SMTP, port 465), sans service d'envoi à ouvrir.

## Conséquences

- `/mise-en-ligne/sante.txt` est public. Il ne contient que l'heure et des noms, comme `disque`, jamais un chiffre ni une adresse.
- Si Cloudflare est en panne, personne n'est prévenu.
- Un changement de mot de passe ou d'adresse demande de relancer l'installation.
- La mise en ligne n'est pas automatique : elle demanderait de donner à GitHub un accès au compte Cloudflare.
