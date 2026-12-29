#!/bin/sh
# Installe ou met à jour la surveillance de JOKKO, qui tourne chez Cloudflare. Guide : docs/surveillance.md
#   ./outils/installer-surveillance.sh          installe, avec les réglages de .env.serveur
#   ./outils/installer-surveillance.sh essai    contrôle les réglages et le code, sans rien mettre en ligne
# À relancer après un changement d'adresses ou de mot de passe dans .env.serveur.
set -eu
cd "$(dirname "$0")/.."

REGLAGES=${REGLAGES:-.env.serveur}
WRANGLER="npx --yes wrangler@4.177.0"

[ -f "$REGLAGES" ] || { echo "$REGLAGES n'existe pas : lancer d'abord outils/serveur-gratuit.sh." >&2; exit 1; }
command -v npx > /dev/null || { echo "Installer Node.js : https://nodejs.org" >&2; exit 1; }

valeur() {
  sed -n "s/^$1=//p" "$REGLAGES" | tail -1
}

manque=
for nom in API_DOMAINE TELEGRAM_BOT_TOKEN TELEGRAM_CHAT_ID ALERTES_EMAILS SMTP_HOTE SMTP_UTILISATEUR SMTP_MOT_DE_PASSE; do
  [ -n "$(valeur "$nom")" ] || manque="$manque $nom"
done
if [ -n "$manque" ]; then
  echo "À remplir dans $REGLAGES, puis relancer la même commande (docs/surveillance.md) :$manque" >&2
  exit 1
fi

# Envoyé à Cloudflare comme secrets : ils ne sont plus lisibles ensuite, même dans son tableau de bord.
umask 077
SECRETS=$(mktemp)
trap 'rm -f "$SECRETS"' EXIT
for nom in TELEGRAM_BOT_TOKEN TELEGRAM_CHAT_ID TELEGRAM_ALERTES_CHAT_ID ALERTES_EMAILS \
  SMTP_HOTE SMTP_PORT SMTP_UTILISATEUR SMTP_MOT_DE_PASSE SMTP_EXPEDITEUR; do
  valeur "$nom" | NOM=$nom node -e '
    const texte = require("node:fs").readFileSync(0, "utf8").trim().replace(/^(["\x27])(.*)\1$/, "$2");
    process.stdout.write(JSON.stringify([process.env.NOM, texte]) + "\n");'
done | node -e '
  const lignes = require("node:fs").readFileSync(0, "utf8").trim().split("\n").map((ligne) => JSON.parse(ligne));
  process.stdout.write(JSON.stringify(Object.fromEntries(lignes)));' > "$SECRETS"

cd surveillance
node --test > /dev/null || { echo "Les tests de la surveillance échouent. Rien n'a été envoyé." >&2; exit 1; }
if [ "${1:-}" = essai ]; then
  $WRANGLER deploy --dry-run --var "SITE:https://$(cd .. && valeur API_DOMAINE)" > /dev/null
  echo "Réglages et code corrects. Rien n'a été mis en ligne."
  exit 0
fi

$WRANGLER whoami > /dev/null 2>&1 || $WRANGLER login
$WRANGLER deploy --secrets-file "$SECRETS" --var "SITE:https://$(cd .. && valeur API_DOMAINE)"
echo "Surveillance installée. Le premier contrôle peut prendre un quart d'heure. Pour l'essayer : docs/surveillance.md"
