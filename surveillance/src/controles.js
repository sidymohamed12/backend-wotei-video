const DELAI_MS = 10_000;
/** La balise où Angular affiche le site. Jamais son nom : il a changé le 31/12/2026, et l'alerte est partie à tort. */
const REPERE_SITE = '<app-root';
/** Le serveur écrit son état chaque minute. Plus vieux, c'est que son contrôle est arrêté. */
const AGE_MAX_MS = 5 * 60_000;

/** Ce que le serveur peut signaler dans `etat/sante.txt` (outils/deploiement/sante.sh). */
const INTERNES = ['disque', 'memoire', 'analyse-media', 'second-serveur', 'versions', 'services', 'deploiement'];

async function lire(adresse, fetch) {
  // Sans redirection suivie : une adresse qui mène ailleurs est une panne.
  const reponse = await fetch(adresse, { redirect: 'manual', signal: AbortSignal.timeout(DELAI_MS) });
  const texte = await reponse.text();
  if (reponse.status !== 200) {
    throw new Error(`réponse ${reponse.status}`);
  }
  return texte;
}

async function reussit(action) {
  try {
    return await action();
  } catch {
    return false;
  }
}

/** Rend `{ nom: vrai si tout va bien }`. Un contrôle absent n'a pas pu être fait : son état ne change pas. */
export async function controler(site, fetch, maintenant = Date.now()) {
  const [siteOk, apiOk, sante] = await Promise.all([
    reussit(async () => (await lire(`${site}/`, fetch)).includes(REPERE_SITE)),
    reussit(async () => 'reglesVersion' in JSON.parse(await lire(`${site}/api/v1/acces`, fetch))),
    lire(`${site}/mise-en-ligne/sante.txt`, fetch).catch(() => null),
  ]);
  const resultats = { site: siteOk, api: apiOk };
  if (!siteOk && sante === null) {
    return resultats;
  }
  const [secondes, ...problemes] = (sante ?? '').trim().split(/\s+/);
  const recent = Math.abs(maintenant - Number(secondes) * 1000) < AGE_MAX_MS;
  resultats.serveur = recent;
  if (recent) {
    for (const nom of INTERNES) {
      resultats[nom] = !problemes.includes(nom);
    }
  }
  return resultats;
}
