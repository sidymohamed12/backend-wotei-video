import assert from 'node:assert/strict';
import { test } from 'node:test';
import { destinataires, prevenir, rediger } from '../src/alertes.js';
import { controler } from '../src/controles.js';
import { evaluer, retenir } from '../src/decision.js';

const SITE = 'https://site.test';
const MAINTENANT = Date.UTC(2026, 11, 29, 12);
const SECONDES = MAINTENANT / 1000;
const MINUTE = 60_000;

/** Répond comme le site : `null` pour une page absente. */
const site = (pages) => async (adresse) => {
  const corps = pages[adresse.replace(SITE, '')];
  return new Response(corps ?? '', { status: corps ? 200 : 503 });
};
const tout = (sante) => ({
  '/': '<title>Un nom</title><app-root></app-root>',
  '/api/v1/acces': '{"reglesVersion":"1"}',
  '/mise-en-ligne/sante.txt': sante,
});

/** Rejoue des contrôles, un par minute, et rend tous les messages. */
function rejouer(suite) {
  let pannes = {};
  return suite.flatMap((resultats, minute) => {
    const { suivantes, messages } = evaluer(pannes, resultats, MAINTENANT + minute * MINUTE);
    pannes = suivantes;
    return messages.map(({ nom, panne }) => `${minute} ${nom} ${panne ? 'panne' : 'retour'}`);
  });
}

test('tout va bien', async () => {
  const resultats = await controler(SITE, site(tout(`${SECONDES} ok`)), MAINTENANT);
  assert.ok(Object.values(resultats).every(Boolean));
  assert.equal(Object.keys(resultats).length, 10);
});

test('une page qui n’est pas le site est une panne', async () => {
  const pages = { ...tout(`${SECONDES} ok`), '/': '<title>Un nom</title>Maintenance' };
  const resultats = await controler(SITE, site(pages), MAINTENANT);
  assert.equal(resultats.site, false);
  assert.equal(resultats.api, true);
});

test('lit les problèmes annoncés par le serveur', async () => {
  const resultats = await controler(SITE, site(tout(`${SECONDES} disque analyse-media second-serveur`)), MAINTENANT);
  assert.equal(resultats.disque, false);
  assert.equal(resultats['analyse-media'], false);
  assert.equal(resultats['second-serveur'], false);
  assert.equal(resultats.memoire, true);
});

test('un état trop vieux ou absent dit que le contrôle du serveur est arrêté', async () => {
  for (const sante of [`${SECONDES - 301} ok`, undefined, 'illisible']) {
    const resultats = await controler(SITE, site(tout(sante)), MAINTENANT);
    assert.deepEqual(resultats, { site: true, api: true, serveur: false });
  }
});

test('serveur éteint : seuls le site et l’API sont en panne, le reste est inconnu', async () => {
  const eteint = async () => {
    throw new TypeError('connexion refusée');
  };
  assert.deepEqual(await controler(SITE, eteint, MAINTENANT), { site: false, api: false });
});

test('prévient à la troisième minute, une seule fois, puis au retour', () => {
  const ko = { api: false };
  assert.deepEqual(rejouer([ko, ko, ko, ko, ko, { api: true }, { api: true }]), ['2 api panne', '5 api retour']);
});

test('une mise en ligne de deux minutes ne prévient personne', () => {
  assert.deepEqual(rejouer([{ api: false }, { api: false }, { api: true }]), []);
});

test('un contrôle qui n’a pas pu être fait ne change rien', () => {
  const ko = { disque: false };
  assert.deepEqual(rejouer([ko, ko, ko, {}, {}, { disque: true }]), ['2 disque panne', '5 disque retour']);
});

test('un message non envoyé est retenté, à l’alerte comme au retour', () => {
  const avant = { api: { depuis: MAINTENANT, annoncee: false, echecs: 2 } };
  const alerte = evaluer(avant, { api: false }, MAINTENANT);
  const ratee = retenir(avant, alerte.suivantes, alerte.messages, []);
  assert.equal(evaluer(ratee, { api: false }, MAINTENANT).messages.length, 1);

  const annoncee = retenir(avant, alerte.suivantes, alerte.messages, alerte.messages);
  const retour = evaluer(annoncee, { api: true }, MAINTENANT);
  const retourRate = retenir(annoncee, retour.suivantes, retour.messages, []);
  assert.equal(evaluer(retourRate, { api: true }, MAINTENANT).messages.length, 1);
  assert.deepEqual(retenir(annoncee, retour.suivantes, retour.messages, retour.messages), {});
});

test('lit la liste des adresses et écarte ce qui n’en est pas une', () => {
  assert.deepEqual(destinataires(' a@x.sn, b@y.com ,,pas-une-adresse, c@z.com>\r\nBcc:d@w.com'), ['a@x.sn', 'b@y.com']);
  assert.deepEqual(destinataires(undefined), []);
});

test('dit l’heure et la durée', () => {
  const message = { texte: 'l’API répond de nouveau', depuis: MAINTENANT, date: MAINTENANT + 7 * MINUTE };
  assert.match(rediger({ ...message, panne: true }).corps, /Depuis 12:00 UTC/);
  assert.match(rediger({ ...message, panne: false }).corps, /duré 7 min/);
});

/** Un serveur de courriel qui note ce qu'il reçoit et répond comme un vrai, en plusieurs lignes et morceaux. */
function fauxServeur(refus) {
  const recu = [];
  let sortie;
  const readable = new ReadableStream({
    start(controleur) {
      sortie = (texte) => controleur.enqueue(new TextEncoder().encode(texte));
      sortie('220 bonjour\r\n');
    },
  });
  const writable = new WritableStream({
    write(morceau) {
      const ligne = new TextDecoder().decode(morceau);
      recu.push(ligne);
      if (refus && ligne.startsWith(refus)) {
        sortie('535 refus\r\n');
      } else if (ligne.startsWith('EHLO')) {
        sortie('250-serveur\r\n250-AUTH PL');
        sortie('AIN\r\n250 8BITMIME\r\n');
      } else if (ligne.startsWith('AUTH')) {
        sortie('235 ok\r\n');
      } else if (ligne.startsWith('DATA')) {
        sortie('354 allez-y\r\n');
      } else if (!ligne.startsWith('QUIT')) {
        sortie('250 ok\r\n');
      }
    },
  });
  return { recu, connect: () => ({ readable, writable, close: async () => undefined }) };
}

const ENV = {
  TELEGRAM_BOT_TOKEN: 'jeton',
  TELEGRAM_CHAT_ID: '1',
  ALERTES_EMAILS: 'a@x.sn,b@y.com',
  SMTP_HOTE: 'smtp.test',
  SMTP_UTILISATEUR: 'robot@x.sn',
  SMTP_MOT_DE_PASSE: 'secret',
};
const PANNE = { nom: 'api', panne: true, texte: 'l’API ne répond plus', depuis: MAINTENANT, date: MAINTENANT };

test('envoie sur Telegram et à toute la liste', async () => {
  const appels = [];
  const { recu, connect } = fauxServeur();
  const fetch = async (adresse, { body }) => (appels.push([adresse, JSON.parse(body)]), new Response('{}'));

  assert.equal(await prevenir(PANNE, { ...ENV, TELEGRAM_ALERTES_CHAT_ID: '-5' }, { fetch, connect }), true);

  assert.equal(appels[0][1].chat_id, '-5');
  assert.deepEqual(
    recu.filter((ligne) => ligne.startsWith('RCPT')),
    ['RCPT TO:<a@x.sn>\r\n', 'RCPT TO:<b@y.com>\r\n'],
  );
  const contenu = recu.find((ligne) => ligne.startsWith('From:'));
  const corps = contenu.split('\r\n\r\n')[1].replace(/\r\n\.\r\n$/, '').replaceAll('\r\n', '');
  assert.match(Buffer.from(corps, 'base64').toString(), /l’API ne répond plus/);
});

test('un moyen en panne n’empêche pas l’autre, et rien de secret n’est noté', async (t) => {
  const notes = t.mock.method(console, 'error', () => undefined);
  const { connect } = fauxServeur('AUTH');
  const telegramOk = async () => new Response('{}');
  const telegramKo = async (adresse) => {
    throw new TypeError(`échec vers ${adresse}`);
  };

  assert.equal(await prevenir(PANNE, ENV, { fetch: telegramOk, connect }), true);
  assert.equal(await prevenir(PANNE, ENV, { fetch: telegramKo, connect: fauxServeur('AUTH').connect }), false);
  assert.doesNotMatch(JSON.stringify(notes.mock.calls.map(({ arguments: a }) => a)), /jeton|secret/);
});
