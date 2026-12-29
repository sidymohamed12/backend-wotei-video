const DELAI_MS = 15_000;

class ErreurCourriel extends Error {
  /** `etape` dit où l'envoi s'est arrêté, sans aucun secret. */
  constructor(etape, code) {
    super(`${etape} : ${code}`);
    this.etape = `courriel, ${etape} : ${code}`;
  }
}

function base64(texte) {
  return btoa(String.fromCharCode(...new TextEncoder().encode(texte)));
}

function entete({ adresses, objet, corps }, expediteur) {
  return [
    `From: JOKKO <${expediteur}>`,
    `To: ${adresses.join(', ')}`,
    `Subject: =?UTF-8?B?${base64(objet)}?=`,
    `Date: ${new Date().toUTCString().replace('GMT', '+0000')}`,
    `Message-ID: <${crypto.randomUUID()}@${expediteur.split('@')[1]}>`,
    'MIME-Version: 1.0',
    'Content-Type: text/plain; charset=utf-8',
    'Content-Transfer-Encoding: base64',
    '',
    base64(corps).replace(/.{76}/g, '$&\r\n'),
  ].join('\r\n');
}

/** Lit les réponses du serveur, qui peuvent tenir sur plusieurs lignes ou arriver en morceaux. */
function lecteur(flux) {
  const reader = flux.getReader();
  const decodeur = new TextDecoder();
  let recu = '';
  return async () => {
    for (;;) {
      const fin = /^(\d{3})(?: .*)?\r?\n/m.exec(recu);
      if (fin) {
        recu = recu.slice(fin.index + fin[0].length);
        return Number(fin[1]);
      }
      const { value, done } = await reader.read();
      if (done) {
        return 0;
      }
      recu += decodeur.decode(value, { stream: true });
    }
  };
}

async function dialoguer(socket, courriel, env) {
  const lire = lecteur(socket.readable);
  const writer = socket.writable.getWriter();
  const expediteur = env.SMTP_EXPEDITEUR || env.SMTP_UTILISATEUR;
  const attendre = async (etape, attendu) => {
    const code = await lire();
    if (code !== attendu) {
      throw new ErreurCourriel(etape, code);
    }
  };
  const dire = async (etape, ligne, attendu) => {
    await writer.write(new TextEncoder().encode(`${ligne}\r\n`));
    await attendre(etape, attendu);
  };
  await attendre('accueil', 220);
  await dire('bonjour', 'EHLO jokko.live', 250);
  await dire('connexion', `AUTH PLAIN ${base64(`\0${env.SMTP_UTILISATEUR}\0${env.SMTP_MOT_DE_PASSE}`)}`, 235);
  await dire('expéditeur', `MAIL FROM:<${expediteur}>`, 250);
  for (const adresse of courriel.adresses) {
    await dire('destinataire', `RCPT TO:<${adresse}>`, 250);
  }
  await dire('contenu', 'DATA', 354);
  await dire('envoi', `${entete(courriel, expediteur)}\r\n.`, 250);
  await writer.write(new TextEncoder().encode('QUIT\r\n'));
}

/** Un seul message pour toute la liste, en TLS dès l'ouverture (port 465). */
export async function envoyerCourriel(courriel, env, connect) {
  const socket = connect(
    { hostname: env.SMTP_HOTE, port: Number(env.SMTP_PORT || 465) },
    { secureTransport: 'on', allowHalfOpen: false },
  );
  let echeance;
  const limite = new Promise((_, refuser) => {
    echeance = setTimeout(() => refuser(new ErreurCourriel('attente', 'trop longue')), DELAI_MS);
  });
  try {
    await Promise.race([dialoguer(socket, courriel, env), limite]);
  } finally {
    clearTimeout(echeance);
    await Promise.resolve(socket.close()).catch(() => undefined);
  }
}
