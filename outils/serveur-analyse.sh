#!/bin/sh
# Installe l'analyse d'image sur un second serveur, relié au premier par un tunnel WireGuard chiffré.
# Guide : docs/second-serveur.md
#   ./outils/serveur-analyse.sh ubuntu@IP_DU_PREMIER ubuntu@IP_DU_SECOND [clé_ssh] [clé_ssh_du_second]
#   ./outils/serveur-analyse.sh --revenir ubuntu@IP_DU_PREMIER [clé_ssh]
# L'analyse du premier serveur reste allumée : l'API y revient toute seule si le second ou la liaison tombe.
# À relancer quand l'adresse d'un serveur change. Ensuite, chaque fusion dans preprod met aussi ce serveur à jour, une fois
# outils/installer-deploiement.sh lancé avec les deux adresses.
set -eu
cd "$(dirname "$0")/.."

REGLAGES=.env.serveur
IMAGE=jokko-analyse-media:serveur
PORT=51820
IP_1=10.204.0.1
IP_2=10.204.0.2

usage() {
  sed -n '4,5s/^# *//p' "$0" >&2
  exit 1
}

vers() {
  cle=$1
  serveur=$2
  shift 2
  ssh ${cle:+-i "$cle"} -o ConnectTimeout=10 "$serveur" "$@"
}
premier() { vers "$CLE_1" "$SERVEUR_1" "$@"; }
second() { vers "$CLE_2" "$SERVEUR_2" "$@"; }

# Change où l'API envoie les images, puis redémarre ce qui a changé.
#   basculer ADRESSE
basculer() {
  premier sh -s "$1" <<'FIN'
set -eu
cd jokko
mkdir -p maj
# Pas pendant une mise en ligne automatique, qui écrit le même fichier.
exec 9> maj/verrou
flock -w 900 9
umask 077
cp .env .env.avant
{ grep -v '^ANALYSE_MEDIA_URL=' .env; echo "ANALYSE_MEDIA_URL=$1"; } > .env.nouveau
mv .env.nouveau .env
demarrer() {
  sudo docker compose --env-file .env -f docker-compose.prod.yml -f docker-compose.gratuit.yml \
    up -d --no-build --wait --wait-timeout 300 < /dev/null
}
if ! demarrer; then
  echo "L'API ne redémarre pas : ancien réglage remis." >&2
  mv .env.avant .env
  demarrer
  exit 1
fi
rm .env.avant
FIN
  # Ici aussi : sinon la prochaine installation remettrait l'ancien réglage.
  (umask 077 && { grep -v '^ANALYSE_MEDIA_URL=' "$REGLAGES"; echo "ANALYSE_MEDIA_URL=$1"; } > "$REGLAGES.nouveau")
  mv "$REGLAGES.nouveau" "$REGLAGES"
}

# Affiche la clé publique. La clé privée est créée sur le serveur et n'en sort jamais.
preparer_tunnel() {
  "$1" sh -s <<'FIN'
set -eu
export DEBIAN_FRONTEND=noninteractive
if ! command -v wg > /dev/null || ! command -v iptables > /dev/null; then
  sudo apt-get update -qq < /dev/null
  sudo apt-get install -y -qq wireguard-tools iptables < /dev/null > /dev/null
fi
sudo sh -c 'umask 077 && mkdir -p /etc/wireguard && { [ -s /etc/wireguard/jokko.cle ] || wg genkey > /etc/wireguard/jokko.cle; }'
sudo sh -c 'wg pubkey < /etc/wireguard/jokko.cle'
FIN
}

# Écrit sur l'entrée du serveur la configuration reçue, puis (re)démarre le tunnel.
demarrer_tunnel() {
  "$1" "sudo sh -c 'umask 077 && cat > /etc/wireguard/jokko.conf' && sudo systemctl enable -q wg-quick@jokko && sudo systemctl restart wg-quick@jokko"
}

if [ "${1:-}" = --revenir ]; then
  SERVEUR_1=${2:-}
  CLE_1=${3:-}
  [ -n "$SERVEUR_1" ] || usage
  basculer http://analyse-media:8000
  premier 'sudo systemctl disable -q --now wg-quick@jokko'
  echo "L'analyse tourne de nouveau sur le premier serveur. Le second peut être supprimé."
  exit
fi

[ $# -ge 2 ] || usage
SERVEUR_1=$1
SERVEUR_2=$2
CLE_1=${3:-}
CLE_2=${4:-$CLE_1}

JETON=$(sed -n 's/^ANALYSE_MEDIA_TOKEN=//p' "$REGLAGES" 2> /dev/null || true)
if [ -z "$JETON" ]; then
  echo "$REGLAGES est introuvable ou incomplet : installer d'abord le premier serveur (docs/deploiement-gratuit.md)." >&2
  exit 1
fi
git fetch -q origin preprod
if [ "$(git rev-parse HEAD)" != "$(git rev-parse FETCH_HEAD)" ]; then
  echo "Ce dossier n'est pas sur la dernière version de preprod. Rien n'a été envoyé." >&2
  exit 1
fi
if ! premier 'grep -q ANALYSE_MEDIA_URL_SECOURS jokko/docker-compose.prod.yml'; then
  echo "Le premier serveur n'a pas encore la version qui sait utiliser un second serveur. Rien n'a été changé." >&2
  exit 1
fi

echo "1/4 Tunnel entre les deux serveurs"
cle_publique_1=$(preparer_tunnel premier)
cle_publique_2=$(preparer_tunnel second)
# Le second appelle le premier : il n'a donc aucun port à ouvrir. Il ne peut rien demander au premier, seulement répondre.
demarrer_tunnel premier <<FIN
[Interface]
Address = $IP_1/32
ListenPort = $PORT
PostUp = wg set %i private-key /etc/wireguard/jokko.cle
PostUp = iptables -t mangle -I PREROUTING -i %i -m conntrack --ctstate NEW -j DROP
PostDown = iptables -t mangle -D PREROUTING -i %i -m conntrack --ctstate NEW -j DROP

[Peer]
PublicKey = $cle_publique_2
AllowedIPs = $IP_2/32
FIN
demarrer_tunnel second <<FIN
[Interface]
Address = $IP_2/32
PostUp = wg set %i private-key /etc/wireguard/jokko.cle
PostUp = iptables -t mangle -I PREROUTING -i %i -p tcp ! --dport 8000 -m conntrack --ctstate NEW -j DROP
PostDown = iptables -t mangle -D PREROUTING -i %i -p tcp ! --dport 8000 -m conntrack --ctstate NEW -j DROP

[Peer]
PublicKey = $cle_publique_1
Endpoint = ${SERVEUR_1#*@}:$PORT
AllowedIPs = $IP_1/32
PersistentKeepalive = 25
FIN
if ! premier "for essai in 1 2 3 4 5 6 7 8 9 10; do ping -c 1 -W 2 $IP_2 > /dev/null 2>&1 && exit 0; sleep 1; done; exit 1"; then
  cat >&2 <<FIN
Les deux serveurs ne se voient pas. Le site n'a pas été changé.
Chez AWS, sur le premier serveur, Security Group > Inbound rules > Add rule :
  Type « Custom UDP », port $PORT, source : l'adresse du second serveur, suivie de /32.
Puis relancer la même commande.
FIN
  exit 1
fi

echo "2/4 Analyse d'image ($(git log -1 --format='%h %s' -- analyse-media))"
second sh -s <<'FIN'
set -eu
export DEBIAN_FRONTEND=noninteractive
if ! sudo docker compose version > /dev/null 2>&1; then
  sudo apt-get update -qq < /dev/null
  sudo apt-get install -y -qq docker.io docker-compose-v2 < /dev/null > /dev/null
fi
# Docker écoute sur l'adresse du tunnel : au redémarrage, le tunnel doit être prêt avant lui.
sudo mkdir -p /etc/systemd/system/docker.service.d
printf '[Unit]\nWants=wg-quick@jokko.service\nAfter=wg-quick@jokko.service\n' \
  | sudo tee /etc/systemd/system/docker.service.d/jokko.conf > /dev/null
sudo systemctl daemon-reload
mkdir -p jokko-analyse
chmod 700 jokko-analyse
FIN
case $(second uname -m) in
  aarch64) plateforme=linux/arm64 ;;
  x86_64) plateforme=linux/amd64 ;;
  *) echo "Processeur du second serveur non prévu." >&2; exit 1 ;;
esac
TRAVAIL=$(mktemp -d)
trap 'rm -rf "$TRAVAIL"' EXIT
git archive HEAD analyse-media docker-compose.analyse.yml outils/charge/image.jpg | tar -xf - -C "$TRAVAIL"
BUILDX_NO_DEFAULT_ATTESTATIONS=1 docker build -q --platform "$plateforme" -t "$IMAGE" "$TRAVAIL/analyse-media" > /dev/null
if [ "$(second "sudo docker image inspect -f '{{.Id}}' $IMAGE 2> /dev/null || true")" != "$(docker image inspect -f '{{.Id}}' "$IMAGE")" ]; then
  docker save "$IMAGE" | gzip -1 | second 'gunzip | sudo docker load -q > /dev/null'
fi
second 'cat > jokko-analyse/docker-compose.yml' < "$TRAVAIL/docker-compose.analyse.yml"
echo "ANALYSE_MEDIA_TOKEN=$JETON" | second 'umask 077 && cat > jokko-analyse/.env && rm -f jokko-analyse/vu'
second 'cd jokko-analyse && sudo docker compose up -d --wait --wait-timeout 120 && sudo docker image prune -f > /dev/null' < /dev/null

echo "3/4 Essai d'une image, du premier serveur au second"
# Le jeton est lu sur le premier serveur : c'est bien celui de l'API qui est essayé.
if ! premier "umask 077; sed -n 's/^ANALYSE_MEDIA_TOKEN=/X-Service-Token: /p' jokko/.env > /tmp/jokko-jeton && curl -fsS -m 10 -H @/tmp/jokko-jeton -H 'Content-Type: image/jpeg' --data-binary @- http://$IP_2:8000/v1/images/analyses; code=\$?; rm -f /tmp/jokko-jeton; exit \$code" < "$TRAVAIL/outils/charge/image.jpg"; then
  echo "Le second serveur ne rend pas de résultat. Le site n'a pas été changé." >&2
  exit 1
fi
echo

echo "4/4 Bascule de l'API"
basculer "http://$IP_2:8000"
echo "L'analyse d'image tourne sur le second serveur, le premier la reprend en cas de panne. Pour revenir en arrière :"
echo "  ./outils/serveur-analyse.sh --revenir $SERVEUR_1${CLE_1:+ $CLE_1}"
