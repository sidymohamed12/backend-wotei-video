#!/bin/sh
# Met JOKKO en ligne depuis cet ordinateur : gratuit, sans compte et sans nom de domaine.
#   ./outils/essai-gratuit.sh           démarre et affiche l'adresse
#   ./outils/essai-gratuit.sh arreter   coupe tout, sans effacer la base
set -eu
cd "$(dirname "$0")/.."

ENV_ESSAI=.env.essai
FRONT=${FRONT_DOSSIER:-../frontend}
SITE_DOSSIER="$FRONT/dist/wotei-video-frontend/browser"
export SITE_DOSSIER

compose() {
  docker compose --env-file "$ENV_ESSAI" -f docker-compose.prod.yml -f docker-compose.essai.yml "$@"
}

creer_reglages() {
  secret_base=$(openssl rand -hex 24)
  mot_de_passe=$(openssl rand -hex 12)
  empreinte=$(docker run --rm httpd:2-alpine htpasswd -nbBC 12 "" "$mot_de_passe" | tr -d ':\r\n')
  umask 077
  cat > "$ENV_ESSAI" <<FIN
# Créé par outils/essai-gratuit.sh. Jamais commité. Mot de passe administrateur : $mot_de_passe
APP_IMAGE=jokko-backend:essai
API_DOMAINE=inutilise
POSTGRES_DB=jokko
DB_URL=jdbc:postgresql://postgres:5432/jokko
DB_USERNAME=jokko
DB_PASSWORD=$secret_base
REDIS_HOST=redis
REDIS_PORT=6379
REDIS_PASSWORD=$(openssl rand -hex 24)
VISITEUR_COOKIE_SECRET=$(openssl rand -hex 32)
COOKIE_DOMAINE=
CORS_ALLOWED_ORIGINS=https://adresse-pas-encore-connue.invalid
ACCES_CODES_INVITATION=$(openssl rand -hex 4)
ADMIN_MOT_DE_PASSE_HASH='$empreinte'
# Clés d'essai publiques de Turnstile : elles acceptent tout le monde.
TURNSTILE_SITE_KEY=1x00000000000000000000AA
TURNSTILE_SECRET=1x0000000000000000000000000000000AA
TELEGRAM_BOT_TOKEN=inutilise
TELEGRAM_CHAT_ID=inutilise
CLOUDFLARE_TURN_KEY_ID=inutilise
CLOUDFLARE_TURN_KEY_SECRET=inutilise
# Facultatif : relais vidéo Cloudflare. Avec ces deux clés, mettre true pour cacher les adresses IP.
ESSAI_RELAIS_FORCE=false
ESSAI_TURN_KEY_ID=
ESSAI_TURN_KEY_SECRET=
FIN
}

if [ "${1:-}" = arreter ]; then
  compose down
  exit 0
fi

[ -f "$ENV_ESSAI" ] || creer_reglages
# Ajouté après coup pour les réglages créés avant la détection de nudité.
grep -q '^ANALYSE_MEDIA_TOKEN=' "$ENV_ESSAI" || echo "ANALYSE_MEDIA_TOKEN=$(openssl rand -hex 32)" >> "$ENV_ESSAI"

echo "1/3 Construction du site"
(cd "$FRONT" && NG_APP_API_URL='' npm run build -- -c production > /dev/null)

echo "2/3 Ouverture du tunnel"
compose up -d --no-deps --force-recreate tunnel
adresse=
essais=0
while [ -z "$adresse" ]; do
  essais=$((essais + 1))
  if [ "$essais" -gt 30 ]; then
    echo "Le tunnel ne répond pas. Dernières lignes :" >&2
    compose logs --tail 10 tunnel >&2
    compose down
    exit 1
  fi
  sleep 1
  adresse=$(compose logs --no-log-prefix tunnel 2>&1 \
    | grep -oE 'https://[a-z0-9-]+\.trycloudflare\.com' | grep -v '//api\.' | tail -1 || true)
done

echo "3/3 Démarrage de l'API"
CORS_ALLOWED_ORIGINS=$adresse compose up -d --build --wait analyse-media app caddy

echo
echo "JOKKO est en ligne : $adresse"
echo "Code d'invitation  : $(sed -n 's/^ACCES_CODES_INVITATION=//p' "$ENV_ESSAI")"
echo "L'adresse change à chaque démarrage. Pour couper : ./outils/essai-gratuit.sh arreter"
