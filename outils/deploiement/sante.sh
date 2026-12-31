#!/bin/sh
# Tourne sur le serveur, chaque minute, installé par outils/installer-deploiement.sh (ADR 0026).
# Écrit dans etat/sante.txt l'heure et le nom de ce qui ne va pas, ou « ok ». Le fichier est public, donc sans aucun chiffre.
# La surveillance extérieure le lit et prévient. S'il n'est plus écrit, elle prévient aussi.
#   sante.sh DOSSIER
set -eu
cd "${1:?dossier de JOKKO}"
DISQUE_MAX=${DISQUE_MAX:-85}
MEMOIRE_MIN=${MEMOIRE_MIN:-10}
# La mise à jour contacte GitHub chaque minute. Une mise en ligne peut durer 20 min.
DEPLOIEMENT_MAX_MIN=${DEPLOIEMENT_MAX_MIN:-60}
# Les deux serveurs se mettent à jour chacun de son côté, à quelques minutes d'écart.
VERSIONS_MAX_MIN=${VERSIONS_MAX_MIN:-20}
MEMINFO=${MEMINFO:-/proc/meminfo}

problemes=
ajouter() {
  problemes="$problemes $1"
}

disque=$(df -P . | awk 'NR == 2 { sub("%", "", $5); print $5 }')
[ "$disque" -lt "$DISQUE_MAX" ] || ajouter disque

# Part encore libre de la mémoire, réserve sur disque comprise.
libre=$(awk '/^(MemTotal|SwapTotal):/ { total += $2 } /^(MemAvailable|SwapFree):/ { libre += $2 }
  END { print int(100 * libre / total) }' "$MEMINFO")
[ "$libre" -ge "$MEMOIRE_MIN" ] || ajouter memoire

conteneurs=$(docker ps -a --filter label=com.docker.compose.project=jokko \
  --format '{{.Label "com.docker.compose.service"}} {{.State}} {{.Status}}')
en_panne() {
  echo "$conteneurs" | grep -E "$1" | grep -vE '^[^ ]+ running ' > /dev/null \
    || echo "$conteneurs" | grep -E "$1" | grep -F '(unhealthy)' > /dev/null
}
# Absent, il est arrêté lui aussi.
if ! echo "$conteneurs" | grep -q '^analyse-media ' || en_panne '^analyse-media '; then ajouter analyse-media; fi
# Second serveur (docs/second-serveur.md) : l'analyse continue ici, mais le site supporte moins de monde.
analyse=$(sed -n 's/^ANALYSE_MEDIA_URL=//p' .env 2> /dev/null | tail -1)
case $analyse in
  '' | http://analyse-media:*) ;;
  *)
    voulue=$(sed -n 's/^ANALYSE_MEDIA_IMAGE=.*@//p' .env | tail -1)
    if ! reponse=$(curl -fsS -m 5 "$analyse/health/readiness" 2> /dev/null); then
      ajouter second-serveur
    # Sans empreinte dans .env, la version a été installée à la main : rien à comparer.
    elif [ -z "$voulue" ] || echo "$reponse" | grep -qF "$voulue"; then
      rm -f maj/versions-differentes
    else
      [ -e maj/versions-differentes ] || touch maj/versions-differentes
      [ -n "$(find maj/versions-differentes -mmin "-$VERSIONS_MAX_MIN")" ] || ajouter versions
    fi ;;
esac
if ! echo "$conteneurs" | grep -q '^app ' || en_panne '^(app|caddy|postgres|redis) '; then ajouter services; fi

if [ -z "$(find maj/registre -mmin "-$DEPLOIEMENT_MAX_MIN" 2> /dev/null)" ]; then ajouter deploiement; fi

echo "$(date +%s) ${problemes:-ok}" | tr -s ' ' > etat/sante.txt.nouveau
chmod 644 etat/sante.txt.nouveau
mv etat/sante.txt.nouveau etat/sante.txt
