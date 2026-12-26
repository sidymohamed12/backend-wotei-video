#!/bin/sh
# Installe ou met à jour JOKKO sur un serveur Ubuntu, depuis cet ordinateur. Guide : docs/deploiement-gratuit.md
#   ./outils/serveur-gratuit.sh ubuntu@ADRESSE_IP [clé_ssh]
# Envoie le dernier commit de l'API et le site construit depuis le dossier du front.
set -eu
cd "$(dirname "$0")/.."

SERVEUR=${1:?"Usage : $0 ubuntu@ADRESSE_IP [clé_ssh]"}
CLE=${2:-}
REGLAGES=.env.serveur
FRONT=${FRONT_DOSSIER:-../frontend}
SITE="$FRONT/dist/wotei-video-frontend/browser"
A_REMPLIR="API_DOMAINE TURNSTILE_SITE_KEY TURNSTILE_SECRET CLOUDFLARE_TURN_KEY_ID CLOUDFLARE_TURN_KEY_SECRET TELEGRAM_BOT_TOKEN TELEGRAM_CHAT_ID"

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
# Adresse du site, sans https://, par exemple jokko-test.duckdns.org
API_DOMAINE=
TURNSTILE_SITE_KEY=
TURNSTILE_SECRET=
CLOUDFLARE_TURN_KEY_ID=
CLOUDFLARE_TURN_KEY_SECRET=
TELEGRAM_BOT_TOKEN=
TELEGRAM_CHAT_ID=

# ---- Déjà rempli ----
# Codes à donner aux testeurs, séparés par des virgules
ACCES_CODES_INVITATION=$(openssl rand -hex 4)
CORS_ALLOWED_ORIGINS=https://\${API_DOMAINE}
COOKIE_DOMAINE=
APP_IMAGE=jokko-backend:serveur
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
  case $1 in *.localhost) return ;; esac
  ip=${SERVEUR#*@}
  vue=$(dig +short A "$1" | tail -1)
  if [ "$vue" != "$ip" ]; then
    echo "$1 mène à « ${vue:-rien} » et non à $ip. Corrige l'adresse IP dans DuckDNS, puis attends une minute." >&2
    exit 1
  fi
}

[ -f "$REGLAGES" ] || creer_reglages
verifier_reglages
DOMAINE=$(valeur API_DOMAINE)
verifier_adresse "$DOMAINE"

echo "1/4 Construction du site ($(git -C "$FRONT" log -1 --format='%h %s'))"
(cd "$FRONT" && NG_APP_API_URL='' npm run build -- -c production > /dev/null)

echo "2/4 Préparation du serveur"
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
  sudo apt-get install -y -qq docker.io docker-compose-v2 docker-buildx > /dev/null
fi
mkdir -p jokko/sauvegardes
chmod 700 jokko
FIN

echo "3/4 Envoi de l'API ($(git log -1 --format='%h %s')) et du site"
# L'ancien code est retiré d'abord, pour qu'un fichier supprimé ne reste pas. Les sauvegardes sont gardées.
git archive HEAD | distant 'cd jokko && find . -mindepth 1 -maxdepth 1 ! -name sauvegardes ! -name site ! -name .env -exec rm -rf {} + && tar -xf -'
# Sans cette variable, macOS ajoute des fichiers cachés « ._ » à l'archive.
COPYFILE_DISABLE=1 tar -C "$SITE" -cf - . | distant 'cd jokko && mkdir -p site && find site -mindepth 1 -delete && tar -xf - -C site 2> /dev/null'
distant 'umask 077 && cat > jokko/.env' < "$REGLAGES"

echo "4/4 Démarrage (plusieurs minutes la première fois)"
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
compose up -d --build --wait --remove-orphans < /dev/null
# Ses fichiers viennent d'être remplacés : il faut le recréer pour qu'il voie les nouveaux.
compose up -d --wait --no-deps --force-recreate caddy < /dev/null
sudo docker image prune -f > /dev/null
FIN

echo
echo "JOKKO est en ligne : https://$DOMAINE"
echo "Code d'invitation  : $(valeur ACCES_CODES_INVITATION)"
