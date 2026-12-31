#!/bin/sh
# Essaie mise-a-jour.sh et mise-a-jour-analyse.sh avec un faux docker. Sous Linux seulement (flock, stat), comme les serveurs.
set -eu
ICI=$(cd "$(dirname "$0")" && pwd)
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT
mkdir -p "$T/bin"
# compose up échoue tant que le .env demande une version « casse ».
cat > "$T/bin/docker" <<FIN
#!/bin/sh
echo "\$*" >> "$T/appels"
case "\$*" in
  "pull -q "*jokko-site*) exit 1 ;;
  "pull "*) [ ! -e "$T/github-muet" ] ;;
  "image inspect "*) cat "$T/empreinte" ;;
  "create "*) echo conteneur ;;
  "cp "*) for d in "\$@"; do :; done; cp -R "$T/livraison/." "\$d" ;;
  *" up "*) ! grep -q casse .env ;;
esac
FIN
chmod +x "$T/bin/docker"
echecs=0

livrer() {
  echo "empreinte-$1" > "$T/empreinte"
  rm -rf "$T/livraison"
  mkdir -p "$T/livraison/docker/caddy-gratuit" "$T/livraison/outils/deploiement"
  for f in prod gratuit analyse; do echo "compose $1" > "$T/livraison/docker-compose.$f.yml"; done
  echo "caddy $1" > "$T/livraison/docker/caddy-gratuit/Caddyfile"
  printf 'APP_IMAGE=api@%s\nANALYSE_MEDIA_IMAGE=analyse@%s\n' "$1" "$1" > "$T/livraison/images.env"
  echo "$1" > "$T/livraison/livraison.txt"
  for f in mise-a-jour sante mise-a-jour-analyse; do echo "echo $f $1" > "$T/livraison/outils/deploiement/$f.sh"; done
}
preparer() {
  rm -rf "$T/jokko" "$T/programmes" "$T/github-muet"
  mkdir -p "$T/jokko/docker/caddy-gratuit" "$T/programmes"
  for f in docker-compose.prod.yml docker-compose.gratuit.yml docker-compose.yml docker/caddy-gratuit/Caddyfile; do
    echo ancien > "$T/jokko/$f"
  done
  printf 'SECRET=garde\nAPP_IMAGE=api@v0\nANALYSE_MEDIA_IMAGE=analyse@v0\n' > "$T/jokko/.env"
  for f in mise-a-jour sante mise-a-jour-analyse; do echo ancien > "$T/programmes/jokko-$f"; done
  : > "$T/appels"
}
# shellcheck disable=SC2034 # lu par les commandes passées à verifier
lancer() {
  code=0
  PATH="$T/bin:$PATH" PROGRAMMES="$T/programmes" sh "$ICI/$1.sh" "$T/jokko" registre > "$T/sortie" 2>&1 || code=$?
}
# verifier NOM COMMANDE : la commande doit réussir.
verifier() {
  if (cd "$T/jokko" && eval "$2"); then echo "OK     $1"; else echo "ECHEC  $1"; cat "$T/sortie"; echecs=1; fi
}

echo "Premier serveur"
preparer; livrer v1; lancer mise-a-jour
verifier "Nouvelle version en ligne" '[ $code = 0 ] && grep -q "v1 ok" etat/api.txt && grep -q api@v1 .env && grep -q SECRET=garde .env'
verifier "Scripts remplacés et exécutables" 'grep -q "sante v1" ../programmes/jokko-sante && grep -q "mise-a-jour v1" ../programmes/jokko-mise-a-jour && [ -x ../programmes/jokko-sante ]'
: > "$T/appels"; lancer mise-a-jour
verifier "Même version : rien ne redémarre" '[ $code = 0 ] && ! grep -q " up " ../appels'
preparer; livrer casse; lancer mise-a-jour
verifier "Version cassée : ancienne remise, scripts gardés" '[ $code = 1 ] && grep -q echec etat/api.txt && grep -q api@v0 .env && grep -q ancien docker-compose.prod.yml && grep -q ancien ../programmes/jokko-sante'
preparer; livrer v2; echo 'if then' > "$T/livraison/outils/deploiement/sante.sh"; lancer mise-a-jour
verifier "Script illisible : pas pris, version en ligne quand même" '[ $code = 0 ] && grep -q "v2 ok" etat/api.txt && grep -q ancien ../programmes/jokko-sante'
preparer; livrer v3; rm -r "$T/livraison/outils"; lancer mise-a-jour
verifier "Livraison sans scripts, comme avant" '[ $code = 0 ] && grep -q "v3 ok" etat/api.txt && grep -q ancien ../programmes/jokko-sante'

echo "Second serveur"
preparer; livrer v1; lancer mise-a-jour-analyse
verifier "Nouvelle version en ligne, script remplacé" '[ $code = 0 ] && grep -q analyse@v1 .env && grep -q SECRET=garde .env && grep -q "compose v1" docker-compose.yml && grep -q "analyse v1" ../programmes/jokko-mise-a-jour-analyse'
: > "$T/appels"; lancer mise-a-jour-analyse
verifier "Même version : rien ne redémarre" '[ $code = 0 ] && ! grep -q " up " ../appels'
preparer; livrer casse; lancer mise-a-jour-analyse
verifier "Version cassée : ancienne remise" '[ $code = 1 ] && grep -q analyse@v0 .env && grep -q ancien docker-compose.yml && grep -q ancien ../programmes/jokko-mise-a-jour-analyse'
preparer; livrer v4; touch "$T/github-muet"; lancer mise-a-jour-analyse
verifier "GitHub muet : rien ne change" '[ $code = 0 ] && grep -q analyse@v0 .env && [ ! -e vu ]'
rm "$T/github-muet"; lancer mise-a-jour-analyse
verifier "GitHub revient : version prise" '[ $code = 0 ] && grep -q analyse@v4 .env'
verifier "Aucun reste de travail" '! ls -d travail.* maj/travail.* 2> /dev/null'
exit $echecs
