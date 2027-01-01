import { envoyerCourriel } from './courriel.js';

const TELEGRAM = 'https://api.telegram.org';

export function rediger({ panne, texte, depuis, date }) {
  const heure = new Date(depuis).toISOString().slice(11, 16);
  const duree = Math.max(1, Math.round((date - depuis) / 60_000));
  return panne
    ? { objet: `WOTEI en panne : ${texte}`, corps: `🔴 WOTEI : ${texte}.\nDepuis ${heure} UTC.` }
    : { objet: `WOTEI rétabli : ${texte}`, corps: `🟢 WOTEI : ${texte}.\nLa panne a duré ${duree} min.` };
}

export function destinataires(liste = '') {
  return liste
    .split(',')
    .map((adresse) => adresse.trim())
    .filter((adresse) => /^[^\s@<>"]+@[^\s@<>"]+\.[^\s@<>"]+$/.test(adresse));
}

async function envoyerTelegram(texte, env, fetch) {
  const reponse = await fetch(`${env.TELEGRAM_API ?? TELEGRAM}/bot${env.TELEGRAM_BOT_TOKEN}/sendMessage`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ chat_id: env.TELEGRAM_ALERTES_CHAT_ID || env.TELEGRAM_CHAT_ID, text: texte }),
    signal: AbortSignal.timeout(10_000),
  });
  if (!reponse.ok) {
    throw new Error(`Telegram a répondu ${reponse.status}`);
  }
}

/** Par tous les moyens réglés. Vrai si au moins un message est parti. */
export async function prevenir(message, env, { fetch, connect }) {
  const { objet, corps } = rediger(message);
  const envois = [];
  if (env.TELEGRAM_BOT_TOKEN) {
    envois.push(envoyerTelegram(corps, env, fetch));
  }
  const adresses = destinataires(env.ALERTES_EMAILS);
  if (adresses.length > 0 && env.SMTP_HOTE) {
    envois.push(envoyerCourriel({ adresses, objet, corps }, env, connect));
  }
  const resultats = await Promise.allSettled(envois);
  for (const { reason } of resultats.filter(({ status }) => status === 'rejected')) {
    // Le message d'une erreur réseau peut contenir l'adresse appelée, donc le jeton : seul son type est noté.
    console.error('Alerte non envoyée', message.nom, reason?.etape ?? reason?.name);
  }
  return resultats.some(({ status }) => status === 'fulfilled');
}
