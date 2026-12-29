#!/bin/sh
# Installe ou met à jour JOKKO sur un serveur Ubuntu, depuis cet ordinateur. Guide : docs/deploiement-gratuit.md
# Ensuite, chaque fusion dans preprod est mise en ligne toute seule : docs/deploiement-automatique.md
#   ./outils/serveur-gratuit.sh ubuntu@ADRESSE_IP [clé_ssh]
# Refuse de partir si l'API ou le site n'est pas sur la dernière version de preprod.
# Construit ici le dernier commit de l'API et le site du dossier du front, puis envoie le résultat : un serveur de
# 2 Go n'aurait pas assez de mémoire pour construire.
set -eu
cd "$(dirname "$0")/.."

SERVEUR=${1:?"Usage : $0 ubuntu@ADRESSE_IP [clé_ssh]"}
CLE=${2:-}
REGLAGES=.env.serveur
FRONT=${FRONT_DOSSIER:-../frontend}
SITE="$FRONT/dist/wotei-video-frontend/browser"
A_REMPLIR="API_DOMAINE TURNSTILE_SITE_KEY TURNSTILE_SECRET CLOUDFLARE_TURN_KEY_ID CLOUDFLARE_TURN_KEY_SECRET TELEGRAM_BOT_TOKEN TELEGRAM_CHAT_ID"

TRAVAIL=$(mktemp -d)
trap 'rm -rf "$TRAVAIL"' EXIT

distant() {
  ssh ${CLE:+-i "$CLE"} -o ConnectTimeout=10 "$SERVEUR" "$@"
}

creer_reglages() {
  secret_base=$(openssl rand -hex 24)
  mot_de_passe=$(openssl rand -hex 12)
  empreinte=$(docker run --rm httpd:2-alpine htpasswd -nbBC 12 "" "$mot_de_passe" | tr -d ':\r\n')
  umask 077
  cat > "$REGLAGES" <<FIN
# Créé par outils/serveur-gratuit.sh. Jamais commité. À garder : il contient tous les mots de passe du serveur.

# ---- À remplir (docs/deploiement-gratuit.md) ----
# Adresse du site, sans https://, par exemple jokko.live
API_DOMAINE=
TURNSTILE_SITE_KEY=
TURNSTILE_SECRET=
CLOUDFLARE_TURN_KEY_ID=
CLOUDFLARE_TURN_KEY_SECRET=
TELEGRAM_BOT_TOKEN=
TELEGRAM_CHAT_ID=
# Facultatif : groupe de l'équipe pour les alertes, sans les codes de connexion
TELEGRAM_ALERTES_CHAT_ID=
# Surveillance (docs/surveillance.md) : adresses à prévenir en cas de panne, séparées par des virgules
ALERTES_EMAILS=
# Boîte qui envoie ces messages, en TLS sur le port 465. Pour Gmail : un « mot de passe d'application »
SMTP_HOTE=
SMTP_PORT=465
SMTP_UTILISATEUR=
SMTP_MOT_DE_PASSE=
# Vide : la même adresse que SMTP_UTILISATEUR
SMTP_EXPEDITEUR=

# ---- Réglages ----
# Minutes avant que deux mêmes personnes puissent se recroiser, même seules en ligne. Vide = tout de suite
RENCONTRE_RECROISER_MINUTES=
# Sévérité de la détection de nudité, entre 0.01 et 0.6, avec un point. Plus bas = plus sévère
SEUIL_SEVERITE=0.25

# WAF : DetectionOnly note sans bloquer, On bloque (docs/waf-et-serveur-ferme.md)
WAF_MODE=DetectionOnly
# Serveur fermé derrière un tunnel Cloudflare (docs/tunnel-cloudflare.md)
COMPOSE_PROFILES=
TUNNEL_TOKEN=
PROXY_PLAGE=
PROXY_ENTETE_IP=
ADRESSE_DIRECTE=
# Autres adresses renvoyées vers le site, séparées par une virgule et une espace, par exemple www.jokko.live
ADRESSES_REDIRIGEES=

# ---- Déjà rempli ----
# Codes à donner aux testeurs, séparés par des virgules
ACCES_CODES_INVITATION=$(openssl rand -hex 4)
CORS_ALLOWED_ORIGINS=https://\${API_DOMAINE}
COOKIE_DOMAINE=
APP_IMAGE=jokko-backend:serveur
ANALYSE_MEDIA_IMAGE=jokko-analyse-media:serveur
POSTGRES_DB=jokko
DB_URL=jdbc:postgresql://postgres:5432/jokko
DB_USERNAME=jokko
DB_PASSWORD=$secret_base
REDIS_HOST=redis
REDIS_PORT=6379
REDIS_PASSWORD=$(openssl rand -hex 24)
VISITEUR_COOKIE_SECRET=$(openssl rand -hex 32)
ANALYSE_MEDIA_TOKEN=$(openssl rand -hex 32)
ADMIN_MOT_DE_PASSE_HASH='$empreinte'
FIN
  echo "Mot de passe administrateur, affiché une seule fois. Note-le dans un endroit sûr : $mot_de_passe"
}

valeur() {
  sed -n "s/^$1=//p" "$REGLAGES"
}

verifier_reglages() {
  manque=
  for nom in $A_REMPLIR; do
    [ -n "$(valeur "$nom")" ] || manque="$manque $nom"
  done
  if [ -n "$manque" ]; then
    echo "À remplir dans $REGLAGES, puis relance la même commande :$manque" >&2
    exit 1
  fi
}

# Une adresse qui mène ailleurs ferait échouer le certificat HTTPS, et les essais sont limités.
verifier_adresse() {
  # http:// : le serveur est fermé, plus aucune adresse ne mène directement à lui.
  case $1 in *.localhost | http://*) return ;; esac
  ip=${SERVEUR#*@}
  vue=$(dig +short A "$1" | tail -1)
  if [ "$vue" != "$ip" ]; then
    echo "$1 mène à « ${vue:-rien} » et non à $ip. Corrige l'entrée A dans la zone DNS du domaine, puis attends sa prise en compte." >&2
    exit 1
  fi
}

# Une ancienne version avec les réglages d'aujourd'hui peut cacher trop d'images, ou ne pas démarrer.
verifier_version() {
  if ! git -C "$1" fetch -q origin preprod; then
    echo "Impossible de lire preprod sur GitHub pour $1. Rien n'a été envoyé." >&2
    exit 1
  fi
  if [ "$(git -C "$1" rev-parse HEAD)" != "$(git -C "$1" rev-parse FETCH_HEAD)" ]; then
    echo "$1 n'est pas sur la dernière version de preprod. Rien n'a été envoyé. Lance d'abord :" >&2
    echo "  git -C \"$1\" switch preprod && git -C \"$1\" pull --ff-only" >&2
    exit 1
  fi
}

# Une image déjà envoyée ne repart pas : la connexion est souvent l'étape la plus lente.
envoyer_image() {
  image=$1
  marque="images/$(echo "$image" | tr '/:' '--')"
  empreinte_image=$(docker image inspect -f '{{.Id}}' "$image")
  if [ "$(distant "sudo docker image inspect $image > /dev/null 2>&1 && cat jokko/$marque 2> /dev/null || true")" = "$empreinte_image" ]; then
    echo "    $image : déjà à jour"
    return
  fi
  echo "    $image : envoi"
  docker save "$image" | gzip -1 | distant 'gunzip | sudo docker load -q > /dev/null'
  distant "echo $empreinte_image > jokko/$marque"
}

[ -f "$REGLAGES" ] || creer_reglages
verifier_reglages
verifier_version "$PWD"
verifier_version "$FRONT"
DOMAINE=$(valeur API_DOMAINE)
DIRECTE=$(valeur ADRESSE_DIRECTE)
verifier_adresse "${DIRECTE:-$DOMAINE}"
for adresse in $(valeur ADRESSES_REDIRIGEES | tr ',' ' '); do
  verifier_adresse "$adresse"
done

echo "1/5 Construction du site ($(git -C "$FRONT" log -1 --format='%h %s'))"
(cd "$FRONT" && NG_APP_API_URL='' npm run build -- -c production > /dev/null)

echo "2/5 Préparation du serveur"
distant sh -s <<'FIN'
set -eu
export DEBIAN_FRONTEND=noninteractive
# Les images Ubuntu d'Oracle bloquent tout sauf SSH. Enregistré avant l'arrivée des règles de Docker.
if command -v netfilter-persistent > /dev/null \
  && ! sudo iptables -C INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT 2> /dev/null; then
  sudo iptables -I INPUT 1 -p tcp -m multiport --dports 80,443 -j ACCEPT
  sudo netfilter-persistent save > /dev/null 2>&1
fi
if ! sudo docker compose version > /dev/null 2>&1; then
  sudo apt-get update -qq
  sudo apt-get install -y -qq docker.io docker-compose-v2 > /dev/null
fi
# Réserve sur disque pour les petits serveurs : un pic de mémoire ralentit au lieu de tout arrêter.
if [ "$(awk '/MemTotal/ {print int($2 / 1048576)}' /proc/meminfo)" -lt 4 ] && [ "$(wc -l < /proc/swaps)" -lt 2 ]; then
  sudo fallocate -l 2G /swapfile
  sudo chmod 600 /swapfile
  sudo mkswap /swapfile > /dev/null
  sudo swapon /swapfile
  echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab > /dev/null
fi
mkdir -p jokko/sauvegardes jokko/images jokko/etat
chmod 700 jokko
FIN

echo "3/5 Construction de l'API ($(git log -1 --format='%h %s'))"
case $(distant uname -m) in
  aarch64) DOCKER_DEFAULT_PLATFORM=linux/arm64 ;;
  x86_64) DOCKER_DEFAULT_PLATFORM=linux/amd64 ;;
  *) echo "Processeur du serveur non prévu." >&2; exit 1 ;;
esac
# Sans attestations, la même version garde la même empreinte et n'est pas renvoyée.
# La base des pays est téléchargée une fois par mois.
PAYS_IP_MOIS=$(date +%Y-%m)
export PAYS_IP_MOIS DOCKER_DEFAULT_PLATFORM BUILDX_NO_DEFAULT_ATTESTATIONS=1
git archive HEAD | tar -xf - -C "$TRAVAIL"
docker compose --env-file "$REGLAGES" --project-directory "$TRAVAIL" \
  -f "$TRAVAIL/docker-compose.prod.yml" -f "$TRAVAIL/docker-compose.gratuit.yml" build --quiet app analyse-media caddy

echo "4/5 Envoi"
envoyer_image "$(valeur APP_IMAGE)"
envoyer_image "$(valeur ANALYSE_MEDIA_IMAGE)"
envoyer_image jokko-caddy:serveur
git archive HEAD docker-compose.prod.yml docker-compose.gratuit.yml docker/caddy-gratuit \
  | distant 'cd jokko && rm -rf docker docker-compose.*.yml && tar -xf -'
# Sans cette variable, macOS ajoute des fichiers cachés « ._ » à l'archive.
COPYFILE_DISABLE=1 tar -C "$SITE" -cf - . | distant 'cd jokko && mkdir -p site && find site -mindepth 1 -delete && tar -xf - -C site 2> /dev/null'
distant 'umask 077 && cat > jokko/.env' < "$REGLAGES"

echo "5/5 Démarrage"
distant sh -s <<'FIN'
set -eu
cd jokko
compose() {
  sudo docker compose --env-file .env -f docker-compose.prod.yml -f docker-compose.gratuit.yml "$@"
}
# Une migration ne s'annule pas : copie de la base avant chaque mise à jour, les 5 dernières sont gardées.
if [ -n "$(compose ps -q --status running postgres)" ]; then
  umask 077
  copie=sauvegardes/$(date +%Y%m%d-%H%M%S).dump
  compose exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB"' < /dev/null > "$copie"
  ls -1t sauvegardes/*.dump | tail -n +6 | xargs -r rm --
fi
compose up -d --no-build --wait --remove-orphans < /dev/null
# Ses fichiers viennent d'être remplacés : il faut le recréer pour qu'il voie les nouveaux.
compose up -d --wait --no-deps --force-recreate caddy < /dev/null
sudo docker image prune -f > /dev/null
FIN

echo
echo "JOKKO est en ligne : https://$DOMAINE"
echo "Code d'invitation  : $(valeur ACCES_CODES_INVITATION)"
