#!/bin/sh
# Attend que le serveur annonce le résultat d'une mise en ligne. Lancé par GitHub Actions.
#   attendre.sh ADRESSE api|site NUMERO
set -eu
adresse="$1/mise-en-ligne/$2.txt"
fin=$(($(date +%s) + ${DELAI:-900}))
while [ "$(date +%s)" -lt "$fin" ]; do
  case $(curl -s -m 10 "$adresse" | head -c 200 || true) in
    "$3 ok") echo "En ligne : $1"; exit 0 ;;
    "$3 echec")
      echo "::error::La nouvelle version n'a pas démarré. L'ancienne a été remise. Voir docs/deploiement-automatique.md."
      exit 1 ;;
  esac
  sleep "${PAUSE:-10}"
done
echo "::error::Le serveur n'a pas répondu à temps. Est-il allumé, et outils/installer-deploiement.sh a-t-il été lancé ?"
exit 1
