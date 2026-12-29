/**
 * Test de charge : des visiteurs simulés entrent, se rencontrent, s'écrivent et envoient des images, comme le site.
 *   node outils/charge/essai-charge.mjs ADRESSE [--visiteurs=70] [--duree=60] [--meme-ip]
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
const ARRIVEES_MS = Math.min(20_000, DUREE_MS / 3);
const RENCONTRE_MS = 25_000;

const image = readFileSync(new URL('image.jpg', import.meta.url));
const mesures = { entree: [], attente: [], image: [], pong: [] };
const compteurs = {};
const compter = (nom) => (compteurs[nom] = (compteurs[nom] ?? 0) + 1);
const fin = Date.now() + DUREE_MS;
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
        this.dire('session.suivant');
      }
    }
  }

  /** Une image toutes les 3 s, puis toutes les 10 s après trois images sûres. */
  async montrer() {
    let suite = 0;
    let precedente = null;
    while (Date.now() < fin) {
      const rencontre = this.rencontre;
      if (!rencontre) {
        await reste(300);
        continue;
      }
      suite = rencontre === precedente ? suite + 1 : 1;
      precedente = rencontre;
      const debut = performance.now();
      const reponse = await this.demander(`/api/v1/rencontres/${rencontre}/images`, {
        method: 'POST',
        headers: { 'Content-Type': 'image/jpeg' },
        body: image,
      });
      const { verdict, code } = await reponse.json().catch(() => ({}));
      if (reponse.ok) {
        mesures.image.push(performance.now() - debut);
      }
      compter(`image ${reponse.status} ${verdict ?? code ?? ''}`);
      await reste(suite >= 3 ? 10_000 : 3_000);
    }
  }
}

function resumer(valeurs) {
  const tri = valeurs.toSorted((a, b) => a - b);
  const rang = (part) => Math.round(tri[Math.min(tri.length - 1, Math.floor(part * tri.length))] ?? 0);
  return `médiane ${rang(0.5)} ms, 95 % sous ${rang(0.95)} ms, maximum ${rang(1)} ms (${tri.length})`;
}

await Promise.all(
  Array.from({ length: VISITEURS }, (_, numero) =>
    new Visiteur(numero).vivre().catch((erreur) => compter(`échec ${erreur.cause?.code ?? erreur.name}`)),
  ),
);
console.log(`${VISITEURS} visiteurs, ${DUREE_MS / 1000} s${MEME_IP ? ', même adresse IP' : ''}`);
console.log(`  Entrée sur le site   : ${resumer(mesures.entree)}`);
console.log(`  Attente d'une personne : ${resumer(mesures.attente)}`);
console.log(`  Analyse d'une image  : ${resumer(mesures.image)}`);
console.log(`  Réponse au ping      : ${resumer(mesures.pong)}`);
console.log(`  ${Object.entries(compteurs).sort().map(([nom, n]) => `${nom} : ${n}`).join(' | ')}`);
