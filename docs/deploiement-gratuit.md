# Mettre JOKKO en ligne gratuitement, 24 h sur 24

Pour la phase de test avec de vraies personnes, sans rien payer et sans acheter de nom de domaine :

- un serveur gratuit, chez **AWS** (6 mois au plus) ou **Oracle** (sans limite de temps) ;
- une adresse fixe **DuckDNS**, par exemple `https://jokko-test.duckdns.org` ;
- le site et l'API sur ce même serveur : le cookie du visiteur passe donc sans domaine acheté. Netlify ne sert pas ici.

Pour passer ensuite sur un nom acheté : [domaine-jokko-live.md](domaine-jokko-live.md).

Compter environ une heure la première fois.

## Choisir le serveur

| | AWS, plan gratuit | Oracle « Always Free » |
|---|---|---|
| Durée | 6 mois au plus, ou jusqu'à la fin du crédit | sans limite |
| Crédit | 100 $ à l'inscription, jusqu'à 100 $ de plus en essayant des services | sans objet |
| Serveur | `t4g.small` : 2 processeurs Arm, 2 Go | 2 processeurs Arm, 12 Go |
| Carte bancaire | AWS annonce qu'elle n'est pas demandée à la plupart des nouveaux clients | demandée en général |
| Risque | à la fin, le compte se ferme et le serveur s'arrête | place souvent manquante ; Oracle peut reprendre un serveur jugé inactif |

Un `t4g.small` à Stockholm, avec son disque et son adresse IP, coûte environ 20 $ par mois (estimation) : 100 $ de crédit durent donc environ 5 mois.

À savoir aussi :

- DuckDNS est un service gratuit, sans garantie. S'il tombe, le site devient introuvable.
- Le relais vidéo est gratuit jusqu'à 1 000 Go par mois, puis 0,05 $ par Go.

Conditions lues le 26/12/2026, à revérifier au moment de s'inscrire.

## 1. Créer les comptes

| Quoi | Où | Ce qu'il faut noter |
|---|---|---|
| Serveur | [AWS](https://aws.amazon.com/free/) ou [Oracle](https://cloud.oracle.com) | l'adresse IP du serveur (point 2) |
| Adresse | [duckdns.org](https://www.duckdns.org) | le nom choisi, par exemple `jokko-test.duckdns.org` |
| Anti-robot | Cloudflare, Turnstile, en autorisant l'adresse DuckDNS | clé du site et clé secrète |
| Relais vidéo | Cloudflare, Realtime > TURN Server | identifiant et clé secrète |
| Alertes | Telegram, `@BotFather` (voir le README) | jeton du robot, numéro de la discussion, et celui du groupe si l'équipe reçoit les alertes |

Le relais est obligatoire : sans lui, chaque personne pourrait lire l'adresse IP de l'autre.

## 2. Créer le serveur

Fabriquer d'abord une clé d'accès. Seul le fichier `.pub` se donne à l'hébergeur.

```bash
ssh-keygen -t ed25519 -f ~/.ssh/jokko -C jokko
```

### Chez AWS

1. À l'inscription, garder le plan gratuit (« Free »). Ne pas activer AWS Organizations : le compte passerait en payant.
2. En haut à droite, garder la région donnée au compte. Pour JOKKO : **Europe (Stockholm) eu-north-1**. Paris demandait le plan payant.
3. EC2 > Key Pairs > Actions > Import key pair : coller le contenu de `~/.ssh/jokko.pub`.
4. EC2 > Launch instance :
   - image **Ubuntu Server 24.04 LTS**, architecture **64-bit (Arm)** ;
   - type **t4g.small**, marqué « Free tier eligible » ;
   - la clé importée ;
   - adresse IP publique activée ;
   - SSH autorisé depuis « My IP », HTTP et HTTPS depuis Internet ;
   - disque de **20 Go gp3**.
5. Noter l'adresse IPv4 publique. Elle reste la même après un redémarrage (« Reboot »), mais **change après « Stop »**.

Si la connexion SSH est refusée plus tard, l'adresse de sa box a sans doute changé : remettre « My IP » dans la règle SSH du Security Group.

### Chez Oracle

1. Compute > Instances > Create instance.
2. Image : **Ubuntu 24.04**. Shape : **VM.Standard.A1.Flex**, 2 OCPU et 12 Go, marqué « Always Free-eligible ».
3. Coller le contenu de `~/.ssh/jokko.pub`, et garder une adresse IP publique.
4. Dans la « Security List » du réseau, ajouter une règle d'entrée depuis `0.0.0.0/0`, en TCP, pour les ports **80** et **443**.

### Adresse

Dans DuckDNS, mettre l'adresse IP du serveur en face du nom choisi.

## 3. Installer

Depuis son ordinateur, avec Docker, Node et le dossier du front à côté de celui du back. Se placer d'abord, dans les deux dossiers, sur `preprod` à jour : sinon, le script refuse de partir et n'envoie rien.

```bash
./outils/serveur-gratuit.sh ubuntu@ADRESSE_IP ~/.ssh/jokko
```

La première fois, le script crée `.env.serveur`, affiche le mot de passe administrateur **une seule fois**, puis s'arrête en disant quoi remplir. Compléter ce fichier avec les valeurs du point 1, puis relancer la même commande.

Le script construit tout sur cet ordinateur, installe Docker sur le serveur, envoie le résultat et démarre. La première fois prend plusieurs minutes, selon la connexion (environ 260 Mo à envoyer) ; ensuite, seul ce qui a changé est envoyé. À la fin, il affiche l'adresse et le code d'invitation.

`.env.serveur` contient tous les mots de passe : le garder dans un endroit sûr, jamais dans Git.

## 4. Vérifier

```bash
curl -i https://jokko-test.duckdns.org/api/v1/acces
```

La réponse attendue est `200`, avec `"pret":false`. Ensuite, faire un vrai appel entre deux téléphones, l'un en Wi-Fi et l'autre en 4G, avec le code d'invitation. La vidéo doit être floue au début, puis nette.

En cas d'échec, lire les journaux sur le serveur :

```bash
ssh -i ~/.ssh/jokko ubuntu@ADRESSE_IP 'cd jokko && sudo docker compose --env-file .env -f docker-compose.prod.yml -f docker-compose.gratuit.yml logs --tail 100 app analyse-media caddy'
```

## 5. Mettre à jour

Une fois le [déploiement automatique](deploiement-automatique.md) installé, chaque fusion dans `preprod` suffit. À la main : relancer la commande du point 3. L'API redémarre : les appels en cours sont coupés un court moment. Le script copie d'abord la base dans `jokko/sauvegardes`, et garde les 5 dernières copies.

Pour changer un réglage, comme les codes d'invitation : modifier `.env.serveur`, puis relancer la même commande.

Le pays des visiteurs vient d'une base libre, téléchargée pendant la construction (27 Mo) et renouvelée au premier envoi de chaque mois.

## 6. Garder une copie de la base ailleurs

Les copies du point 5 restent sur le serveur : elles disparaissent avec lui. Pour en télécharger une :

```bash
scp -i ~/.ssh/jokko 'ubuntu@ADRESSE_IP:jokko/sauvegardes/*.dump' .
```

**Chez AWS, le faire absolument avant la fin du plan gratuit** : le compte se ferme et les données deviennent inaccessibles.

Une copie automatique chaque nuit, hors du serveur, reste à faire.

## 7. Avant d'inviter des personnes

- L'adresse de contact est affichée dans les règles d'usage.
- Une alerte Telegram arrive bien.
- `ACCES_CODES_INVITATION` n'est pas vide : seules les personnes invitées entrent.

## Sources

- https://aws.amazon.com/free/terms/ et https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier-plans.html
- https://aws.amazon.com/free/compute/ (serveurs compris dans le plan gratuit)
- https://docs.oracle.com/en-us/iaas/Content/FreeTier/resourceref.htm
- https://blogs.oracle.com/developers/post/enabling-network-traffic-to-ubuntu-images-in-oracle-cloud-infrastructure
- https://developers.cloudflare.com/realtime/turn/faq/
- https://publicsuffix.org/list/public_suffix_list.dat (`duckdns.org` y figure : chaque nom y est un site à part, avec ses propres cookies)
