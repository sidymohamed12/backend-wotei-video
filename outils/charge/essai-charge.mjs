/**
 * Test de charge : des visiteurs simulés entrent, se rencontrent, s'écrivent et envoient des images, comme le site.
 *   node outils/charge/essai-charge.mjs ADRESSE [--visiteurs=70] [--duree=60] [--appel=30] [--arrivee=20]
 *     [--signalements=0] [--ancienne-cadence] [--meme-ip]
 * --appel : durée moyenne d'un appel, en secondes. --arrivee : temps que mettent les visiteurs à arriver, en secondes, un
 * tiers de l'essai au plus. --signalements : part des appels finis par un signalement pour nudité,
 * en %. --ancienne-cadence : une image toutes les 10 s jusqu'à la fin de l'appel, comme avant l'ADR 0028.
 * Seulement sur une copie locale (docs/test-de-charge.md) : chaque visiteur annonce sa propre adresse IP, ce que le
 * vrai serveur refuse à juste titre. La vidéo n'est pas simulée : elle ne passe jamais par le serveur.
 */
import { readFileSync } from 'node:fs';
import { setTimeout as attendre } from 'node:timers/promises';

const [adresse, ...options] = process.argv.slice(2);
const site = URL.canParse(adresse ?? '') ? new URL(adresse) : null;
if (!['localhost', '127.0.0.1'].includes(site?.hostname)) {
  console.error('Usage : essai-charge.mjs http://localhost:PORT. Refusé sur toute autre adresse que cet ordinateur.');
  process.exit(1);
}
const option = (nom, defaut) =>
  Number(options.find((texte) => texte.startsWith(`--${nom}=`))?.split('=')[1] ?? defaut);
const VISITEURS = option('visiteurs', 70);
const DUREE_MS = option('duree', 60) * 1000;
const MEME_IP = options.includes('--meme-ip');
/** Les arrivées sont étalées, comme après un message partagé dans un groupe. */
const ARRIVEES_MS = Math.min(option('arrivee', 20) * 1000, DUREE_MS / 3);
const RENCONTRE_MS = option('appel', 30) * 1000;
const PART_SIGNALEMENTS = option('signalements', 0) / 100;
const ANCIENNE_CADENCE = options.includes('--ancienne-cadence');
const IMAGES_SURES_DE_SUITE = 3;
/** Au-delà, le site propose d'afficher l'image sans vérification. */
const PATIENCE_MS = 3_000;

const image = readFileSync(new URL('image.jpg', import.meta.url));
const mesures = { entree: [], attente: [], image: [], nette: [], pong: [] };
/** Images envoyées et analysées, pendant l'arrivée des visiteurs puis une fois tout le monde là. */
const images = { arrivee: { envoyees: 0, analysees: 0 }, ensuite: { envoyees: 0, analysees: 0 } };
const compteurs = {};
const compter = (nom) => (compteurs[nom] = (compteurs[nom] ?? 0) + 1);
const depart = Date.now();
const fin = depart + DUREE_MS;
const hasard = (min, max) => min + Math.random() * (max - min);
const reste = (ms) => attendre(Math.max(0, Math.min(ms, fin - Date.now())));

class Visiteur {
  cookies = new Map();
  rencontre = null;

  constructor(numero) {
    this.ip = MEME_IP ? '41.82.0.1' : `41.82.${Math.floor(numero / 250)}.${(numero % 250) + 1}`;
  }

  entetes(plus = {}) {
    const cookie = [...this.cookies].map(([nom, valeur]) => `${nom}=${valeur}`).join('; ');
    const jeton = this.cookies.get('XSRF-TOKEN');
    return {
      'X-Forwarded-For': this.ip,
      Origin: site.origin,
      ...(cookie && { Cookie: cookie }),
      ...(jeton && { 'X-XSRF-TOKEN': decodeURIComponent(jeton) }),
      ...plus,
    };
  }

  async demander(chemin, init = {}) {
    const reponse = await fetch(new URL(chemin, site), { ...init, headers: this.entetes(init.headers) });
    for (const ligne of reponse.headers.getSetCookie()) {
      const [nom, valeur] = ligne.split(';')[0].split(/=(.*)/s);
      this.cookies.set(nom, valeur);
    }
    return reponse;
  }

  async vivre() {
    await attendre(hasard(0, ARRIVEES_MS));
    const debut = performance.now();
    const { reglesVersion } = await (await this.demander('/api/v1/acces')).json();
    const entree = await this.demander('/api/v1/acces/visiteurs', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ reglesVersion, majeurDeclare: true, jetonTurnstile: 'XXXX.DUMMY.TOKEN.XXXX' }),
    });
    compter(`entrée ${entree.status}`);
    if (!entree.ok) {
      return;
    }
    mesures.entree.push(performance.now() - debut);
    await this.ouvrir();
    await Promise.all([this.pinguer(), this.changer(), this.montrer()]);
    this.socket.close(1000);
  }

  ouvrir() {
    const url = new URL('/ws/v1', site);
    url.protocol = 'ws:';
    this.socket = new WebSocket(url, { headers: this.entetes() });
    this.socket.onmessage = ({ data }) => this.recevoir(JSON.parse(data));
    this.socket.onclose = ({ code }) => compter(`fermeture ${code}`);
    return new Promise((resoudre) => {
      this.socket.onopen = () => {
        compter('connexion ouverte');
        this.chercher();
        resoudre();
      };
      this.socket.onerror = () => {
        compter('connexion refusée');
        resoudre();
      };
    });
  }

  dire(type, data = {}, rencontreId = this.rencontre) {
    if (this.socket.readyState === WebSocket.OPEN) {
      this.socket.send(JSON.stringify({ v: 1, type, rencontreId, data }));
    }
  }

  chercher() {
    this.debutRecherche = performance.now();
    this.dire('file.rejoindre', { appel: 'VIDEO' }, null);
  }

  recevoir({ type, rencontreId, data }) {
    if (type === 'pong') {
      mesures.pong.push(performance.now() - this.debutPing);
    } else if (type === 'appariement.trouve') {
      mesures.attente.push(performance.now() - this.debutRecherche);
      this.rencontre = rencontreId;
      this.debutRencontre = Date.now();
      this.negocier(data.role);
    } else if (type === 'session.terminee' && rencontreId === this.rencontre) {
      this.rencontre = null;
      // Le temps de lire pourquoi, comme sur le site.
      setTimeout(() => this.chercher(), 1_200);
    } else if (type === 'erreur') {
      compter(`erreur ${data.code}`);
    }
  }

  /** Le poids et le nombre des messages d'une vraie mise en relation. */
  negocier(role) {
    this.dire(role === 'INITIATEUR' ? 'rtc.offre' : 'rtc.reponse', { sdp: 'v=0\r\n'.padEnd(4_000, 'a') });
    for (let i = 0; i < 8; i++) {
      this.dire('rtc.ice', { candidate: { candidate: 'candidate:1 1 udp 1 192.0.2.1 9 typ relay', sdpMid: '0' } });
    }
  }

  async pinguer() {
    while (Date.now() < fin) {
      this.debutPing = performance.now();
      this.dire('ping');
      await reste(10_000);
    }
  }

  async changer() {
    while (Date.now() < fin) {
      await reste(hasard(4_000, 8_000));
      if (this.rencontre) {
        this.dire('chat.message', { texte: 'Bonjour, ça va ? Tu es de quelle ville ?' });
      }
      if (this.rencontre && Math.random() < 6_000 / RENCONTRE_MS / 2) {
        await this.quitter(this.rencontre);
      }
    }
  }

  async quitter(rencontre) {
    if (Math.random() >= PART_SIGNALEMENTS) {
      this.dire('session.suivant');
      return;
    }
    const gardees = Math.floor((Date.now() - this.debutRencontre - 6_000) / 10_000);
    const reponse = await this.demander('/api/v1/signalements', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ rencontreId: rencontre, motif: 'NUDITE' }),
    });
    compter(`signalement ${reponse.status}`);
    // Les captures gardées par le navigateur, 5 au plus, et celle prise au moment du signalement.
    for (let i = 0; i <= Math.min(5, Math.max(0, gardees)); i++) {
      await this.envoyerImage(rencontre);
    }
  }

  /** Rend le verdict, ou `undefined` si l'image n'a pas été analysée. */
  async envoyerImage(rencontre) {
    const periode = Date.now() - depart < ARRIVEES_MS + 6_000 ? images.arrivee : images.ensuite;
    periode.envoyees++;
    const debut = performance.now();
    const reponse = await this.demander(`/api/v1/rencontres/${rencontre}/images`, {
      method: 'POST',
      headers: { 'Content-Type': 'image/jpeg' },
      body: image,
    });
    const { verdict, code } = await reponse.json().catch(() => ({}));
    if (reponse.ok) {
      periode.analysees++;
      mesures.image.push(performance.now() - debut);
    }
    compter(`image ${reponse.status} ${verdict ?? code ?? ''}`);
    return verdict;
  }

  /** Une image toutes les 3 s jusqu'à trois images sûres de suite, puis plus rien jusqu'à la rencontre suivante. */
  async montrer() {
    let sures = 0;
    let nette = false;
    let precedente = null;
    while (Date.now() < fin) {
      const rencontre = this.rencontre;
      if (rencontre !== precedente) {
        precedente = rencontre;
        sures = 0;
        nette = false;
      }
      const controleFini = sures >= IMAGES_SURES_DE_SUITE;
      if (!rencontre || (controleFini && !ANCIENNE_CADENCE)) {
        await reste(300);
        continue;
      }
      const debutRencontre = this.debutRencontre;
      const verdict = await this.envoyerImage(rencontre);
      if (verdict === 'SURE') {
        sures++;
      } else if (verdict || ANCIENNE_CADENCE) {
        // Avant l'ADR 0028, une image refusée remettait aussi le compte à zéro.
        sures = 0;
      }
      if (sures > 0 && !nette) {
        nette = true;
        mesures.nette.push(Date.now() - debutRencontre);
      }
      await this.patienter(rencontre, sures >= IMAGES_SURES_DE_SUITE ? 10_000 : 3_000);
    }
  }

  /** La minuterie du site s'arrête avec l'appel : la rencontre suivante est vérifiée tout de suite. */
  async patienter(rencontre, ms) {
    const echeance = Date.now() + ms;
    while (this.rencontre === rencontre && Date.now() < Math.min(echeance, fin)) {
      await attendre(100);
    }
  }
}

function resumer(valeurs) {
  const tri = valeurs.toSorted((a, b) => a - b);
  const rang = (part) => Math.round(tri[Math.min(tri.length - 1, Math.floor(part * tri.length))] ?? 0);
  return `médiane ${rang(0.5)} ms, 95 % sous ${rang(0.95)} ms, maximum ${rang(1)} ms (${tri.length})`;
}

const part = (nombre, total) => (total ? `${((100 * nombre) / total).toFixed(1)} %` : 'aucune');
const analysees = ({ envoyees, analysees }) => `${part(analysees, envoyees)} (${analysees} sur ${envoyees})`;

await Promise.all(
  Array.from({ length: VISITEURS }, (_, numero) =>
    new Visiteur(numero).vivre().catch((erreur) => compter(`échec ${erreur.cause?.code ?? erreur.name}`)),
  ),
);
const cadence = ANCIENNE_CADENCE ? 'ancienne cadence' : 'contrôle du début seulement';
console.log(
  `${VISITEURS} visiteurs, ${DUREE_MS / 1000} s, appels de ${RENCONTRE_MS / 1000} s, ${cadence}${MEME_IP ? ', même adresse IP' : ''}`,
);
console.log(`  Entrée sur le site   : ${resumer(mesures.entree)}`);
console.log(`  Attente d'une personne : ${resumer(mesures.attente)}`);
console.log(`  Analyse d'une image  : ${resumer(mesures.image)}`);
const total = {
  envoyees: images.arrivee.envoyees + images.ensuite.envoyees,
  analysees: images.arrivee.analysees + images.ensuite.analysees,
};
console.log(`  Images analysées     : ${analysees(total)}`);
console.log(`    pendant l'arrivée  : ${analysees(images.arrivee)}`);
console.log(`    ensuite            : ${analysees(images.ensuite)}`);
const rapides = mesures.nette.filter((ms) => ms <= PATIENCE_MS).length;
console.log(`  Image nette          : ${resumer(mesures.nette)}, ${part(rapides, mesures.attente.length)} des appels sous 3 s`);
console.log(`  Réponse au ping      : ${resumer(mesures.pong)}`);
console.log(`  ${Object.entries(compteurs).sort().map(([nom, n]) => `${nom} : ${n}`).join(' | ')}`);
