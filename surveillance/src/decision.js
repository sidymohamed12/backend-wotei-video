/** Trois minutes de suite : une mise en ligne coupe l'API une minute environ, et ne doit réveiller personne. */
const ECHECS_AVANT_ALERTE = 3;

const TEXTES = {
  site: ['le site ne répond plus', 'le site répond de nouveau'],
  api: ['l’API ne répond plus : personne ne peut entrer', 'l’API répond de nouveau'],
  serveur: [
    'le serveur ne donne plus son état : son contrôle interne est arrêté',
    'le serveur donne de nouveau son état',
  ],
  disque: ['le disque du serveur est presque plein', 'le disque du serveur a de nouveau de la place'],
  memoire: ['le serveur n’a presque plus de mémoire', 'le serveur a de nouveau assez de mémoire'],
  'analyse-media': [
    'la détection de nudité est arrêtée : les images restent floues',
    'la détection de nudité remarche',
  ],
  'second-serveur': [
    'le second serveur ne répond plus : le premier analyse les images à sa place, le site supporte moins de monde',
    'le second serveur analyse de nouveau les images',
  ],
  versions: [
    'les deux serveurs n’ont pas la même version de la détection de nudité',
    'les deux serveurs ont de nouveau la même version',
  ],
  services: ['un service du serveur est arrêté', 'tous les services du serveur tournent'],
  deploiement: [
    'la mise en ligne automatique est arrêtée, ou son jeton GitHub a expiré',
    'la mise en ligne automatique remarche',
  ],
};

/** Compare les contrôles à ce qui était déjà en panne. Rend le nouvel état et les messages à envoyer. */
export function evaluer(pannes, resultats, maintenant) {
  const suivantes = { ...pannes };
  const messages = [];
  for (const [nom, ok] of Object.entries(resultats)) {
    const panne = pannes[nom];
    if (!ok) {
      const suite = { ...(panne ?? { depuis: maintenant, annoncee: false }), echecs: (panne?.echecs ?? 0) + 1 };
      if (!suite.annoncee && suite.echecs >= ECHECS_AVANT_ALERTE) {
        suite.annoncee = true;
        messages.push({ nom, panne: true, texte: TEXTES[nom][0], depuis: suite.depuis, date: maintenant });
      }
      suivantes[nom] = suite;
    } else if (panne) {
      delete suivantes[nom];
      if (panne.annoncee) {
        messages.push({ nom, panne: false, texte: TEXTES[nom][1], depuis: panne.depuis, date: maintenant });
      }
    }
  }
  return { suivantes, messages };
}

/** Ce qui n'a pas pu être annoncé reste à annoncer. */
export function retenir(pannes, suivantes, messages, partis) {
  const etat = { ...suivantes };
  for (const message of messages.filter((attendu) => !partis.includes(attendu))) {
    etat[message.nom] = message.panne ? { ...suivantes[message.nom], annoncee: false } : pannes[message.nom];
  }
  return etat;
}
