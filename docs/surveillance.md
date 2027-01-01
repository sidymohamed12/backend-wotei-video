# Surveillance

Un message Telegram et un e-mail partent quand WOTEI tombe en panne, puis quand il revient. Raisons de ce choix : [ADR 0026](adr/0026-surveillance-exterieure.md).

```mermaid
flowchart LR
  C[Cloudflare, chaque minute] -->|page d'accueil| S[Site]
  C -->|/api/v1/acces| A[API]
  C -->|/mise-en-ligne/sante.txt| E[État écrit par le serveur]
  C -->|3 échecs de suite, puis au retour| T[Telegram et e-mails]
```

| Panne annoncée | Quand |
|---|---|
| Le site ne répond plus | la page d'accueil n'est pas rendue en 10 s, ou n'est pas celle du site (balise `<app-root>` absente) |
| L'API ne répond plus | même chose pour l'API, donc aussi pour la base ou Redis arrêtés |
| Le serveur ne donne plus son état | `sante.txt` a plus de 5 min |
| Disque presque plein | plus de 85 % |
| Presque plus de mémoire | moins de 10 % libres, réserve sur disque comprise |
| Détection de nudité arrêtée | `analyse-media` absent ou en mauvaise santé |
| Second serveur d'analyse injoignable | l'analyse continue sur le premier, qui supporte moins de monde ([détail](second-serveur.md)) |
| Les deux serveurs n'ont pas la même version | depuis plus de 20 min. Lire les journaux du second ([détail](second-serveur.md#mises-à-jour)) |
| Un service est arrêté | API, Caddy, base ou Redis |
| Mise en ligne automatique arrêtée | le serveur n'a pas pu lire les images de GitHub depuis 1 h : minuterie arrêtée ou jeton expiré |

Une panne est annoncée à la troisième minute, une seule fois. Une mise en ligne normale est plus courte et ne prévient personne.

## Installer

1. Mettre à jour le serveur, pour qu'il écrive son état. La commande redemande le jeton GitHub ([guide](deploiement-automatique.md)) :

```bash
./outils/installer-deploiement.sh ubuntu@ADRESSE_IP ~/.ssh/jokko
```

2. Ajouter ces lignes dans `.env.serveur`. Les adresses sont une liste, séparée par des virgules :

```text
ALERTES_EMAILS=premiere@exemple.com,deuxieme@exemple.com
SMTP_HOTE=smtp.gmail.com
SMTP_PORT=465
SMTP_UTILISATEUR=adresse-qui-envoie@gmail.com
SMTP_MOT_DE_PASSE=
SMTP_EXPEDITEUR=
```

   Pour Gmail, `SMTP_MOT_DE_PASSE` est un mot de passe d'application, et non celui du compte : <https://myaccount.google.com/apppasswords>. Toute autre boîte convient si elle accepte le port 465.

3. Installer. La première fois, une page de Cloudflare s'ouvre pour autoriser l'accès au compte :

```bash
./outils/installer-surveillance.sh
```

Telegram utilise le robot déjà réglé. Le message va dans `TELEGRAM_ALERTES_CHAT_ID` s'il est rempli, sinon dans `TELEGRAM_CHAT_ID`.

## Changer les adresses

Modifier `ALERTES_EMAILS` dans `.env.serveur`, puis relancer `./outils/installer-surveillance.sh`. Aucun code à toucher.

## Essayer

Sans rien couper : arrêter le contrôle du serveur. Le message arrive en 8 minutes environ.

```bash
ssh -i ~/.ssh/jokko ubuntu@ADRESSE_IP 'sudo systemctl stop jokko-sante.timer'
```

Le remettre. Le message de retour arrive en 1 à 2 minutes :

```bash
ssh -i ~/.ssh/jokko ubuntu@ADRESSE_IP 'sudo systemctl start jokko-sante.timer'
```

Une vraie panne : couper l'API quand personne n'est en ligne. Le message arrive en 3 à 4 minutes. **Elle ne revient pas toute seule.**

```bash
ssh -i ~/.ssh/jokko ubuntu@ADRESSE_IP 'sudo docker stop jokko-app-1'
```

```bash
ssh -i ~/.ssh/jokko ubuntu@ADRESSE_IP 'sudo docker start jokko-app-1'
```

## Si aucun message n'arrive

Dans le tableau de bord de Cloudflare : **Workers & Pages > jokko-surveillance > Logs**. « Alerte non envoyée » dit où l'envoi s'est arrêté, par exemple `courriel, connexion : 535` pour un mauvais mot de passe.
