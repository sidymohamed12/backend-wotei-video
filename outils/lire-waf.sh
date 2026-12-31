#!/bin/sh
# Résume ce que le WAF a bloqué, ou aurait bloqué en DetectionOnly. Ne change rien sur le serveur.
#   ./outils/lire-waf.sh ubuntu@ADRESSE_IP [clé_ssh]
#   ./outils/lire-waf.sh - < waf.log                          depuis un journal déjà sous la main
# Lit tout ce qui est gardé, 14 jours au plus, mises en ligne comprises.
# Le tri se fait sur le serveur : ni les adresses IP des visiteurs, ni ce qu'ils ont écrit n'arrivent ici.
set -eu
SERVEUR=${1:?"Usage : $0 ubuntu@ADRESSE_IP [clé_ssh]"}
CLE=${2:-}

RESUME=$(cat <<'FIN'
import collections, json, re, sys

requetes, dates = {}, []
for ligne in sys.stdin:
    debut = ligne.find('{"level"')
    if debut < 0 or '"http.handlers.waf"' not in ligne:
        continue
    try:
        entree = json.loads(ligne[debut:])
    except ValueError:
        continue
    texte = entree["msg"]
    champ = lambda nom: (re.findall(r'\[%s "((?:[^"\\]|\\.)*)"\]' % nom, texte) or [""])[-1]
    dates.append(entree["ts"])
    requete = requetes.setdefault(champ("unique_id"), {"regles": set(), "bloquee": False})
    requete["client"] = (re.findall(r'\[client "([^"]*)"\]', texte) or [""])[0]
    chemin = champ("uri").split("?")[0]
    requete["route"] = re.sub(r"[0-9a-f]{8}-[0-9a-f-]{27}", "{id}", chemin)[:70]
    numero = champ("id")
    if numero in ("949110", "10002"):
        requete["bloquee"] = True
    if numero not in ("949110", "980170"):
        requete["regles"].add((numero, re.sub(r"\s+", " ", champ("msg"))[:70]))

if not requetes:
    sys.exit("Aucune requête suspecte dans ces journaux.")
import datetime
jour = lambda t: datetime.datetime.fromtimestamp(t, datetime.timezone.utc).strftime("%d/%m %H:%M")
bloquees = [r for r in requetes.values() if r["bloquee"]]
print(f"Du {jour(min(dates))} au {jour(max(dates))} UTC : {len(requetes)} requêtes suspectes, dont {len(bloquees)} bloquées (ou à bloquer).")

routes = collections.defaultdict(list)
for requete in bloquees:
    routes[requete["route"]].append(requete)
# Un scanner visite des pages qui n'existent pas. Une fausse alerte touche une vraie route, d'où leur place en tête.
vraie = lambda route: route == "/" or route.startswith(("/api/v1/", "/ws/"))
for titre, garder in (("\nVraies routes, à regarder une par une", vraie), ("\nAutres adresses, sans doute des robots", lambda r: not vraie(r))):
    choisies = sorted((x for x in routes.items() if garder(x[0])), key=lambda x: -len(x[1]))
    if not choisies:
        continue
    print(titre)
    for route, liste in choisies[:15]:
        print(f"  {len(liste):5} fois, {len({r['client'] for r in liste})} adresse(s) : {route}")
        if garder is vraie:
            for (numero, nom), n in collections.Counter(x for r in liste for x in r["regles"]).most_common(6):
                print(f"          {n:5} x règle {numero} : {nom}")
    if len(choisies) > 15:
        print(f"        et {len(choisies) - 15} autres adresses")
FIN
)

if [ "$SERVEUR" = - ]; then
  exec python3 -c "$RESUME"
fi
# Le programme part par l'entrée standard : rien à protéger dans la ligne de commande distante.
printf '%s\n' "$RESUME" | ssh ${CLE:+-i "$CLE"} -o ConnectTimeout=10 "$SERVEUR" '
  t=$(mktemp) && trap "rm -f $t" EXIT && cat > "$t"
  caddy=$(sudo docker ps -qf label=com.docker.compose.project=jokko -f label=com.docker.compose.service=caddy)
  # Les jours passés sont compressés.
  sudo docker exec "$caddy" sh -c "cd /journaux && for f in *.gz; do [ ! -f \"\$f\" ] || zcat \"\$f\"; done; cat waf*.log" < /dev/null | python3 "$t"'
