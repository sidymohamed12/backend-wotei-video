#!/bin/sh
# Installe le déploiement automatique et le contrôle du serveur, une seule fois. Guide : docs/deploiement-automatique.md
#   ./outils/installer-deploiement.sh ubuntu@ADRESSE_IP [clé_ssh]
# Demande un jeton GitHub qui sait seulement lire les images. Il va directement sur le serveur, jamais dans un fichier ici.
set -eu
cd "$(dirname "$0")/.."

SERVEUR=${1:?"Usage : $0 ubuntu@ADRESSE_IP [clé_ssh]"}
CLE=${2:-}
COMPTE=${COMPTE_GITHUB:-sidymohamed12}

distant() {
  ssh ${CLE:+-i "$CLE"} -o ConnectTimeout=10 "$SERVEUR" "$@"
}

distant 'test -f jokko/.env' || {
  echo "JOKKO n'est pas encore sur ce serveur : lancer d'abord outils/serveur-gratuit.sh." >&2
  exit 1
}

printf 'Jeton GitHub (read:packages), rien ne s'\''affiche : '
trap 'stty echo 2> /dev/null || true' EXIT
stty -echo
read -r jeton
stty echo
echo
printf '%s' "$jeton" | distant "sudo docker login ghcr.io -u $COMPTE --password-stdin" > /dev/null

distant 'cat > /tmp/jokko-mise-a-jour.sh' < outils/deploiement/mise-a-jour.sh
distant 'cat > /tmp/jokko-sante.sh' < outils/deploiement/sante.sh
distant sh -s "$COMPTE" <<'FIN'
set -eu
command -v rsync > /dev/null || { sudo apt-get update -qq < /dev/null; sudo apt-get install -y -qq rsync < /dev/null > /dev/null; }
sudo install -m 755 -o root -g root /tmp/jokko-mise-a-jour.sh /usr/local/bin/jokko-mise-a-jour
sudo install -m 755 -o root -g root /tmp/jokko-sante.sh /usr/local/bin/jokko-sante
rm /tmp/jokko-mise-a-jour.sh /tmp/jokko-sante.sh
sudo tee /etc/systemd/system/jokko-mise-a-jour.service > /dev/null <<UNITE
[Unit]
Description=Met JOKKO à jour depuis les images publiées par GitHub
After=docker.service network-online.target
Wants=network-online.target

[Service]
Type=oneshot
ExecStart=/usr/local/bin/jokko-mise-a-jour $HOME/jokko ghcr.io/$1
TimeoutStartSec=20min
UNITE
sudo tee /etc/systemd/system/jokko-mise-a-jour.timer > /dev/null <<'UNITE'
[Unit]
Description=Cherche une nouvelle version de JOKKO chaque minute

[Timer]
OnCalendar=minutely
AccuracySec=5s

[Install]
WantedBy=timers.target
UNITE
sudo tee /etc/systemd/system/jokko-sante.service > /dev/null <<UNITE
[Unit]
Description=Écrit l'état du serveur de JOKKO, lu par la surveillance extérieure
After=docker.service

[Service]
Type=oneshot
ExecStart=/usr/local/bin/jokko-sante $HOME/jokko
TimeoutStartSec=50s
UNITE
sudo tee /etc/systemd/system/jokko-sante.timer > /dev/null <<'UNITE'
[Unit]
Description=Contrôle le serveur de JOKKO chaque minute

[Timer]
OnCalendar=minutely
AccuracySec=5s

[Install]
WantedBy=timers.target
UNITE
sudo systemctl daemon-reload
sudo systemctl enable --now -q jokko-mise-a-jour.timer jokko-sante.timer
FIN

echo "Déploiement automatique installé : chaque fusion dans preprod sera mise en ligne."
echo "Contrôle du serveur installé. Pour être prévenu d'une panne : ./outils/installer-surveillance.sh"
