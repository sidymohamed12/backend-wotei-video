#!/bin/sh
# Tourne sur le second serveur, chaque minute, installé par outils/installer-deploiement.sh (ADR 0027).
# Va chercher l'analyse d'image de la dernière version publiée depuis preprod. Si elle ne démarre pas, l'ancienne revient.
# Pendant le changement, l'API analyse les images sur le premier serveur.
#   mise-a-jour-analyse.sh DOSSIER REGISTRE     par exemple /home/ubuntu/jokko-analyse ghcr.io/sidymohamed12
set -eu
DOSSIER=${1:?dossier de l’analyse}
REGISTRE=${2:?registre des images}
VERSION=${VERSION:-preprod}
ATTENTE_DEMARRAGE=${ATTENTE_DEMARRAGE:-120}
PROGRAMMES=${PROGRAMMES:-/usr/local/bin}

cd "$DOSSIER"
umask 077
PROPRIETAIRE=$(stat -c %u:%g .)
exec 9> verrou
flock -n 9 || exit 0
TRAVAIL=$(mktemp -d travail.XXXXXX)
trap 'rm -rf "$TRAVAIL"; chown -R "$PROPRIETAIRE" .' EXIT

demarrer() {
  docker compose --env-file .env -f docker-compose.yml \
    up -d --no-build --wait --wait-timeout "$ATTENTE_DEMARRAGE" --remove-orphans < /dev/null
}

livraison=$REGISTRE/jokko-livraison:$VERSION
docker pull -q "$livraison" > /dev/null || exit 0
empreinte=$(docker image inspect -f '{{.Id}}' "$livraison")
[ "$empreinte" != "$(cat vu 2> /dev/null || true)" ] || exit 0
conteneur=$(docker create "$livraison" rien)
docker cp -q "$conteneur:/contenu/." "$TRAVAIL"
docker rm "$conteneur" > /dev/null
numero=$(cat "$TRAVAIL/livraison.txt")

if [ ! -f "$TRAVAIL/docker-compose.analyse.yml" ]; then
  echo "Version $numero sans fichier pour le second serveur, rien n'a été changé" >&2
  echo "$empreinte" > vu
  exit 0
fi
image=$(sed -n 's/^ANALYSE_MEDIA_IMAGE=//p' "$TRAVAIL/images.env" | tail -1)
# GitHub ne répond pas : nouvel essai dans une minute.
docker pull -q "$image" > /dev/null || exit 0
echo "$empreinte" > vu

cp docker-compose.yml "$TRAVAIL/ancien.yml"
cp .env "$TRAVAIL/ancien.env"
{ grep -v '^ANALYSE_MEDIA_IMAGE=' .env; echo "ANALYSE_MEDIA_IMAGE=$image"; } > .env.nouveau
mv .env.nouveau .env
cat "$TRAVAIL/docker-compose.analyse.yml" > docker-compose.yml

if ! demarrer; then
  echo "La version $numero ne démarre pas, retour à l'ancienne" >&2
  cat "$TRAVAIL/ancien.yml" > docker-compose.yml
  cat "$TRAVAIL/ancien.env" > .env
  demarrer || echo "L'ancienne version ne redémarre pas non plus" >&2
  exit 1
fi
echo "Version $numero en ligne"
docker image prune -af > /dev/null

# Ce script se remplace lui-même. L'échange se fait d'un coup : celui qui tourne finit avec l'ancien fichier.
nouveau=$TRAVAIL/outils/deploiement/mise-a-jour-analyse.sh
if sh -n "$nouveau"; then
  install -m 755 "$nouveau" "$PROGRAMMES/jokko-mise-a-jour-analyse.nouveau"
  mv "$PROGRAMMES/jokko-mise-a-jour-analyse.nouveau" "$PROGRAMMES/jokko-mise-a-jour-analyse"
fi
