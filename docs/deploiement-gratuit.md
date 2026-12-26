# Mettre JOKKO en ligne gratuitement, 24 h sur 24

Pour la phase de test avec de vraies personnes, sans rien payer et sans acheter de nom de domaine :

- un serveur **Oracle Cloud « Always Free »**, allumé en permanence ;
- une adresse fixe **DuckDNS**, par exemple `https://jokko-test.duckdns.org` ;
- le site et l'API sur ce même serveur : le cookie du visiteur passe donc sans domaine acheté. Netlify ne sert pas ici.

Compter environ une heure la première fois.

## À savoir avant de choisir

- **Oracle peut manquer de place** au moment de créer le serveur : il faut alors réessayer plus tard.
- **Oracle peut reprendre un serveur qu'il juge inactif** sur 7 jours. Garder une copie de la base hors du serveur (point 6).
- L'inscription chez Oracle passe en général par une carte bancaire, pour vérifier l'identité. Ne créer que des ressources marquées « Always Free ».
- DuckDNS est un service gratuit, sans garantie. S'il tombe, le site devient introuvable.
- Le relais vidéo est gratuit jusqu'à 1 000 Go par mois, puis 0,05 $ par Go.

Conditions lues le 26/12/2026, à revérifier au moment de s'inscrire.

## 1. Créer les comptes

| Quoi | Où | Ce qu'il faut noter |
|---|---|---|
| Serveur | [cloud.oracle.com](https://cloud.oracle.com) | la région se choisit une fois pour toutes ; Paris ou Marseille sont proches du Sénégal |
| Adresse | [duckdns.org](https://www.duckdns.org) | le nom choisi, par exemple `jokko-test.duckdns.org` |
| Anti-robot | Cloudflare, Turnstile, en autorisant l'adresse DuckDNS | clé du site et clé secrète |
| Relais vidéo | Cloudflare, Realtime > TURN Server | identifiant et clé secrète |
| Alertes | Telegram, `@BotFather` (voir le README) | jeton du robot et numéro de la discussion |

Le relais est obligatoire : sans lui, chaque personne pourrait lire l'adresse IP de l'autre.

## 2. Créer le serveur chez Oracle

1. Compute > Instances > Create instance.
2. Image : **Ubuntu 24.04**. Shape : **VM.Standard.A1.Flex**, 2 OCPU et 12 Go, marqué « Always Free-eligible ».
3. Ajouter sa clé SSH publique, ou télécharger celle qu'Oracle propose.
4. Garder une adresse IP publique, de préférence « Reserved » : elle ne change pas si le serveur est recréé.
5. Dans la « Security List » du réseau, ajouter deux règles d'entrée depuis `0.0.0.0/0`, en TCP : ports **80** et **443**.

Puis, dans DuckDNS, mettre l'adresse IP du serveur en face du nom choisi.

## 3. Installer

Depuis son ordinateur, avec Docker, Node et le dossier du front à côté de celui du back. Se placer d'abord, dans les deux dossiers, sur la version à publier : le script envoie le dernier commit.

```bash
./outils/serveur-gratuit.sh ubuntu@ADRESSE_IP ~/.ssh/ma_cle
```

La première fois, le script crée `.env.serveur`, affiche le mot de passe administrateur **une seule fois**, puis s'arrête en disant quoi remplir. Compléter ce fichier avec les valeurs du point 1, puis relancer la même commande.

Le script installe Docker, ouvre les ports, envoie le code et démarre tout. La première fois prend plusieurs minutes. À la fin, il affiche l'adresse et le code d'invitation.

`.env.serveur` contient tous les mots de passe : le garder dans un endroit sûr, jamais dans Git.

## 4. Vérifier

```bash
curl -i https://jokko-test.duckdns.org/api/v1/acces
```

La réponse attendue est `200`, avec `"pret":false`. Ensuite, faire un vrai appel entre deux téléphones, l'un en Wi-Fi et l'autre en 4G, avec le code d'invitation. La vidéo doit être floue au début, puis nette.

En cas d'échec, lire les journaux sur le serveur :

```bash
ssh -i ~/.ssh/ma_cle ubuntu@ADRESSE_IP 'cd jokko && sudo docker compose --env-file .env -f docker-compose.prod.yml -f docker-compose.gratuit.yml logs --tail 100 app analyse-media caddy'
```

## 5. Mettre à jour

Relancer la commande du point 3. L'API redémarre : les appels en cours sont coupés un court moment. Le script copie d'abord la base dans `jokko/sauvegardes`, et garde les 5 dernières copies.

Pour changer un réglage, comme les codes d'invitation : modifier `.env.serveur`, puis relancer la même commande.

## 6. Garder une copie de la base ailleurs

Les copies du point 5 restent sur le serveur : elles disparaissent avec lui. Pour en télécharger une :

```bash
scp -i ~/.ssh/ma_cle 'ubuntu@ADRESSE_IP:jokko/sauvegardes/*.dump' .
```

Une copie automatique chaque nuit, hors du serveur, reste à faire.

## 7. Avant d'inviter des personnes

- L'adresse de contact est affichée dans les règles d'usage.
- Une alerte Telegram arrive bien.
- `ACCES_CODES_INVITATION` n'est pas vide : seules les personnes invitées entrent.

## Sources

- https://docs.oracle.com/en-us/iaas/Content/FreeTier/resourceref.htm
- https://blogs.oracle.com/developers/post/enabling-network-traffic-to-ubuntu-images-in-oracle-cloud-infrastructure
- https://developers.cloudflare.com/realtime/turn/faq/
- https://publicsuffix.org/list/public_suffix_list.dat (`duckdns.org` y figure : chaque nom y est un site à part, avec ses propres cookies)
