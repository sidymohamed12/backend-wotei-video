#!/bin/sh
# Essaie sante.sh avec un faux serveur : docker, le disque et la mémoire sont imités.
set -eu
ICI=$(cd "$(dirname "$0")" && pwd)
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT
mkdir -p "$T/bin" "$T/jokko/etat" "$T/jokko/maj"
printf '#!/bin/sh\ncat "%s/conteneurs"\n' "$T" > "$T/bin/docker"
printf '#!/bin/sh\nprintf "Systeme 1 1 1 Capacite Monte\\n/dev/x 1 1 1 %%s%%%% /\\n" "$(cat "%s/disque")"\n' "$T" > "$T/bin/df"
printf '#!/bin/sh\ncat "%s/reponse"\nexit "$(cat "%s/curl")"\n' "$T" "$T" > "$T/bin/curl"
chmod +x "$T/bin/docker" "$T/bin/df" "$T/bin/curl"
echecs=0

preparer() {
  echo 40 > "$T/disque"
  printf 'MemTotal: 1900 kB\nMemAvailable: 600 kB\nSwapTotal: 2000 kB\nSwapFree: 1500 kB\n' > "$T/memoire"
  printf '%s running Up 2 hours (healthy)\n' app analyse-media postgres redis > "$T/conteneurs"
  echo 'caddy running Up 2 hours' >> "$T/conteneurs"
  touch "$T/jokko/maj/registre"
  : > "$T/jokko/.env"
  echo 0 > "$T/curl"
  echo '{"status":"UP","image":"registre/analyse@sha256:aaa"}' > "$T/reponse"
  rm -f "$T/jokko/maj/versions-differentes"
}

verifier() {
  PATH="$T/bin:$PATH" MEMINFO="$T/memoire" sh "$ICI/sante.sh" "$T/jokko"
  obtenu=$(cut -d' ' -f2- "$T/jokko/etat/sante.txt")
  if [ "$obtenu" = "$2" ]; then echo "OK     $1"; else echo "ECHEC  $1 : « $obtenu » au lieu de « $2 »"; echecs=1; fi
  preparer
}

preparer
verifier "Tout va bien" ok
echo 91 > "$T/disque"; verifier "Disque presque plein" disque
printf 'MemTotal: 1900 kB\nMemAvailable: 90 kB\nSwapTotal: 2000 kB\nSwapFree: 10 kB\n' > "$T/memoire"
verifier "Plus de mémoire" memoire
printf 'MemTotal: 1900 kB\nMemAvailable: 60 kB\nSwapTotal: 0 kB\nSwapFree: 0 kB\n' > "$T/memoire"
verifier "Plus de mémoire, sans réserve" memoire
sed -i.bak 's/^analyse-media .*/analyse-media running Up 1 hour (unhealthy)/' "$T/conteneurs"
verifier "Détection de nudité en panne" analyse-media
sed -i.bak '/^analyse-media/d' "$T/conteneurs"; verifier "Détection de nudité absente" analyse-media
second_serveur() {
  echo 'ANALYSE_MEDIA_URL=http://10.204.0.2:8000' > "$T/jokko/.env"
}
second_serveur; verifier "Détection de nudité sur un second serveur" ok
second_serveur; echo 7 > "$T/curl"; verifier "Second serveur injoignable" second-serveur
version() {
  second_serveur
  echo "ANALYSE_MEDIA_IMAGE=registre/analyse@sha256:$1" >> "$T/jokko/.env"
}
version aaa; verifier "Second serveur à la même version" ok
version bbb; verifier "Versions différentes depuis peu" ok
version bbb; touch -t 202601010000 "$T/jokko/maj/versions-differentes"; verifier "Versions différentes depuis longtemps" versions
version aaa; touch -t 202601010000 "$T/jokko/maj/versions-differentes"; verifier "Versions de nouveau égales" ok
sed -i.bak 's/^redis .*/redis exited Exited (1) 3 minutes ago/' "$T/conteneurs"; verifier "Redis arrêté" services
: > "$T/conteneurs"; verifier "Aucun conteneur" "analyse-media services"
touch -t 202601010000 "$T/jokko/maj/registre"; verifier "Mise en ligne arrêtée" deploiement
rm "$T/jokko/maj/registre"; verifier "Mise en ligne jamais vue" deploiement
exit $echecs
