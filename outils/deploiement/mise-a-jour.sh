#!/bin/sh
# Tourne sur le serveur, chaque minute, installé par outils/installer-deploiement.sh (ADR 0019).
# Va chercher la dernière version publiée depuis preprod. Si l'API ne démarre pas, l'ancienne revient.
#   mise-a-jour.sh DOSSIER REGISTRE     par exemple /home/ubuntu/jokko ghcr.io/sidymohamed12
set -eu
DOSSIER=${1:?dossier de JOKKO}
REGISTRE=${2:?registre des images}
VERSION=${VERSION:-preprod}
ATTENTE_DEMARRAGE=${ATTENTE_DEMARRAGE:-300}
PROGRAMMES=${PROGRAMMES:-/usr/local/bin}

cd "$DOSSIER"
umask 077
mkdir -p maj sauvegardes site
install -d -m 755 etat
# Les fichiers restent à la personne qui se connecte en SSH, même si ce script tourne en root.
PROPRIETAIRE=$(stat -c %u:%g .)

# Une mise à jour à la fois.
exec 9> maj/verrou
flock -n 9 || exit 0

TRAVAIL=$(mktemp -d maj/travail.XXXXXX)
trap 'rm -rf "$TRAVAIL"; chown -R "$PROPRIETAIRE" maj sauvegardes site etat' EXIT

compose() {
  docker compose --env-file .env -f docker-compose.prod.yml -f docker-compose.gratuit.yml "$@" < /dev/null
}

lire() {
  sed -n "s/^$2=//p" "$1" | tail -1
}

# Remplace une valeur de .env d'un seul coup : jamais de fichier à moitié écrit.
ecrire_reglage() {
  { grep -v "^$1=" .env; echo "$1=$2"; } > .env.nouveau || return 1
  chown "$PROPRIETAIRE" .env.nouveau
  mv .env.nouveau .env
}

# Affiché sur le site, à /mise-en-ligne/ : GitHub Actions y lit le résultat.
ecrire_etat() {
  echo "$2" > "etat/$1.txt.nouveau"
  chmod 644 "etat/$1.txt.nouveau"
  mv "etat/$1.txt.nouveau" "etat/$1.txt"
}

# Réussit seulement si une version pas encore essayée a été publiée. Son contenu arrive dans $TRAVAIL/$1.
#   nouvelle_version api|site IMAGE
nouvelle_version() {
  image="$REGISTRE/$2:$VERSION"
  docker pull -q "$image" > /dev/null || return 1
  # Preuve que GitHub répond et que le jeton est valable, lue par sante.sh.
  touch maj/registre
  empreinte=$(docker image inspect -f '{{.Id}}' "$image")
  [ "$empreinte" != "$(cat "maj/$1.vu" 2> /dev/null || true)" ] || return 1
  conteneur=$(docker create "$image" rien) || return 1
  mkdir "$TRAVAIL/$1"
  docker cp -q "$conteneur:/contenu/." "$TRAVAIL/$1" || return 1
  docker rm "$conteneur" > /dev/null
  numero=$(cat "$TRAVAIL/$1/livraison.txt")
}

poser_fichiers() {
  for fichier in docker-compose.prod.yml docker-compose.gratuit.yml; do
    cat "$1/$fichier" > "$fichier" || return 1
  done
  mkdir -p docker/caddy-gratuit
  cat "$1/docker/caddy-gratuit/Caddyfile" > docker/caddy-gratuit/Caddyfile || return 1
  chmod -R a+rX docker
  ecrire_reglage APP_IMAGE "$(lire "$1/images.env" APP_IMAGE)" || return 1
  ecrire_reglage ANALYSE_MEDIA_IMAGE "$(lire "$1/images.env" ANALYSE_MEDIA_IMAGE)"
}

demarrer() {
  compose up -d --no-build --wait --wait-timeout "$ATTENTE_DEMARRAGE" --remove-orphans || return 1
  # Vérifie la configuration avant de la prendre. Les connexions ouvertes ne sont pas coupées.
  compose exec -T caddy caddy reload --config /etc/caddy/Caddyfile
}

# Une migration ne s'annule pas : copie de la base avant chaque mise à jour, les 5 dernières sont gardées.
sauvegarder_base() {
  copie=sauvegardes/$(date +%Y%m%d-%H%M%S).dump
  # shellcheck disable=SC2016
  if ! compose exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB"' > "$copie"; then
    rm -f "$copie"
    return 1
  fi
  # shellcheck disable=SC2012
  ls -1t sauvegardes/*.dump | tail -n +6 | xargs -r rm --
}

# Les scripts du serveur suivent la version en ligne, celui-ci compris. L'échange se fait d'un coup : celui qui tourne
# finit avec l'ancien fichier. Un script illisible n'est pas pris.
installer_programmes() {
  for nom in mise-a-jour sante; do
    nouveau=$1/outils/deploiement/$nom.sh
    # Une version d'avant ce mécanisme ne les contient pas.
    [ -f "$nouveau" ] || continue
    sh -n "$nouveau" || return 1
    install -m 755 "$nouveau" "$PROGRAMMES/jokko-$nom.nouveau" || return 1
    mv "$PROGRAMMES/jokko-$nom.nouveau" "$PROGRAMMES/jokko-$nom" || return 1
  done
}

mettre_api_a_jour() {
  livraison=$TRAVAIL/api
  docker pull -q "$(lire "$livraison/images.env" APP_IMAGE)" > /dev/null || return 0
  docker pull -q "$(lire "$livraison/images.env" ANALYSE_MEDIA_IMAGE)" > /dev/null || return 0
  echo "API : version $numero trouvée"
  echo "$empreinte" > maj/api.vu

  if ! sauvegarder_base; then
    echo "API : la copie de la base a échoué, rien n'a été changé" >&2
    ecrire_etat api "$numero echec"
    return 1
  fi

  ancien=$TRAVAIL/ancien
  mkdir -p "$ancien/docker"
  cp docker-compose.prod.yml docker-compose.gratuit.yml "$ancien"
  cp -R docker/caddy-gratuit "$ancien/docker"
  grep -E '^(APP_IMAGE|ANALYSE_MEDIA_IMAGE)=' .env > "$ancien/images.env"

  if poser_fichiers "$livraison" && demarrer; then
    ecrire_etat api "$numero ok"
    echo "API : version $numero en ligne"
    installer_programmes "$livraison" || echo "Scripts du serveur : pas remplacés, les anciens restent" >&2
    # Le serveur ne sert qu'à JOKKO : les images qui ne tournent plus sont effacées.
    docker image prune -af > /dev/null
    return 0
  fi

  echo "API : la version $numero ne démarre pas, retour à l'ancienne. Derniers journaux :" >&2
  compose logs --tail 40 app >&2 || true
  poser_fichiers "$ancien"
  demarrer || echo "API : l'ancienne version ne redémarre pas non plus" >&2
  ecrire_etat api "$numero echec"
  return 1
}

# Les nouveaux fichiers sont échangés à la fin, puis les anciens effacés : aucune coupure.
mettre_site_a_jour() {
  echo "$empreinte" > maj/site.vu
  rm "$TRAVAIL/site/livraison.txt"
  if [ ! -s "$TRAVAIL/site/index.html" ]; then
    echo "Site : version $numero vide, rien n'a été changé" >&2
    ecrire_etat site "$numero echec"
    return 1
  fi
  chmod -R a+rX "$TRAVAIL/site"
  if ! rsync -a --delay-updates --delete-after "$TRAVAIL/site/" site/; then
    ecrire_etat site "$numero echec"
    return 1
  fi
  ecrire_etat site "$numero ok"
  echo "Site : version $numero en ligne"
}

resultat=0
if nouvelle_version api jokko-livraison; then mettre_api_a_jour || resultat=1; fi
if nouvelle_version site jokko-site; then mettre_site_a_jour || resultat=1; fi
exit $resultat
